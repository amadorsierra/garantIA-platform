package es.uma.garantia.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.sun.net.httpserver.HttpServer;

import es.uma.garantia.ia.ErrorServicioIa.Motivo;
import tools.jackson.databind.json.JsonMapper;

/**
 * Pruebas de integración del cliente de DeepSeek (P11, actividad 3).
 *
 * Un servidor HTTP local hace de DeepSeek: así se prueban la petición válida, las respuestas
 * inesperadas y los errores de comunicación sin clave real, sin coste y sin depender de la red.
 */
class ClienteDeepSeekTest {

	private static final String CLAVE = "sk-prueba";
	private static final PeticionIa PETICION = new PeticionIa("Eres un asistente.", "Hola", true);

	private final JsonMapper json = JsonMapper.builder().build();
	private HttpServer servidor;
	private final AtomicReference<Respuesta> respuesta = new AtomicReference<>();
	private final AtomicReference<String> cuerpoRecibido = new AtomicReference<>();
	private final AtomicReference<String> autorizacionRecibida = new AtomicReference<>();
	private final AtomicInteger peticiones = new AtomicInteger();

	private record Respuesta(int estado, String cuerpo, long esperaMs) {
	}

	@BeforeEach
	void arrancarServidor() throws IOException {
		servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		servidor.createContext("/chat/completions", intercambio -> {
			peticiones.incrementAndGet();
			cuerpoRecibido.set(new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			autorizacionRecibida.set(intercambio.getRequestHeaders().getFirst("Authorization"));
			Respuesta r = respuesta.get();
			if (r.esperaMs() > 0) {
				try {
					Thread.sleep(r.esperaMs());
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				}
			}
			byte[] bytes = r.cuerpo().getBytes(StandardCharsets.UTF_8);
			intercambio.getResponseHeaders().add("Content-Type", "application/json");
			intercambio.sendResponseHeaders(r.estado(), bytes.length == 0 ? -1 : bytes.length);
			try (OutputStream salida = intercambio.getResponseBody()) {
				salida.write(bytes);
			} catch (IOException e) {
				// El cliente ya se fue (prueba de tiempo agotado)
			}
		});
		servidor.start();
	}

	@AfterEach
	void pararServidor() {
		servidor.stop(0);
	}

	private void responder(int estado, String cuerpo) {
		respuesta.set(new Respuesta(estado, cuerpo, 0));
	}

	private ClienteDeepSeek cliente(String clave, int timeoutSegundos) {
		String url = "http://127.0.0.1:" + servidor.getAddress().getPort() + "/chat/completions";
		PropiedadesIa propiedades = new PropiedadesIa(url, "deepseek-flash", clave, timeoutSegundos, 600, "v2");
		return new ClienteDeepSeek(propiedades, json, HttpClient.newHttpClient());
	}

	private ClienteDeepSeek cliente() {
		return cliente(CLAVE, 5);
	}

	private static String respuestaChat(String contenido, String finishReason) {
		String valor = contenido == null ? "null" : "\"" + contenido.replace("\"", "\\\"") + "\"";
		return """
				{"id": "abc", "object": "chat.completion", "model": "deepseek-flash",
				 "choices": [{"index": 0, "message": {"role": "assistant", "content": %s}, "finish_reason": "%s"}],
				 "usage": {"prompt_tokens": 120, "completion_tokens": 30, "total_tokens": 150}}
				""".formatted(valor, finishReason);
	}

	// --- Petición válida ---

	@Test
	void peticionValidaDevuelveElContenidoGenerado() {
		responder(200, respuestaChat("{\"similares\": []}", "stop"));

		assertThat(cliente().completar(PETICION)).isEqualTo("{\"similares\": []}");
	}

	@Test
	void enviaLaClaveEnLaCabeceraYLosParametrosNecesarios() {
		responder(200, respuestaChat("ok", "stop"));

		cliente().completar(PETICION);

		assertThat(autorizacionRecibida.get()).isEqualTo("Bearer " + CLAVE);
		Map<String, Object> cuerpo = cuerpoEnviado();
		assertThat(cuerpo).containsEntry("model", "deepseek-flash")
				.containsEntry("stream", false)
				.containsEntry("max_tokens", 600)
				.containsEntry("thinking", Map.of("type", "disabled"))
				.containsEntry("response_format", Map.of("type", "json_object"));
		assertThat(cuerpo.get("messages")).isEqualTo(List.of(
				Map.of("role", "system", "content", "Eres un asistente."),
				Map.of("role", "user", "content", "Hola")));
	}

	@Test
	void sinSalidaJsonNoPideElFormatoJson() {
		responder(200, respuestaChat("ok", "stop"));

		cliente().completar(new PeticionIa("Eres un asistente.", "Hola", false));

		assertThat(cuerpoEnviado()).doesNotContainKey("response_format");
	}

	@SuppressWarnings("unchecked")
	private Map<String, Object> cuerpoEnviado() {
		return json.readValue(cuerpoRecibido.get(), Map.class);
	}

	// --- Respuesta inesperada ---

	@Test
	void cuerpoVacio() {
		responder(200, "");
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}

	@Test
	void cuerpoQueNoEsJson() {
		responder(200, "<html>Mantenimiento</html>");
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}

	@Test
	void sinOpciones() {
		responder(200, "{\"id\": \"abc\", \"choices\": []}");
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}

	@Test
	void estructuraDistintaDeLaEsperada() {
		responder(200, "{\"resultado\": \"hola\"}");
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}

	@Test
	void contenidoNulo() {
		responder(200, respuestaChat(null, "stop"));
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}

	@Test
	void contenidoEnBlancoComoCuandoFallaElModoJson() {
		// DeepSeek sustituye por espacios un JSON que no reconoce, con finish_reason "stop"
		responder(200, respuestaChat("      ", "stop"));
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INESPERADA));
	}

	@Test
	void respuestaCortadaPorElLimiteDeTokens() {
		responder(200, respuestaChat("{\"similares\": [{\"id\": 1, \"mot", "length"));
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.RESPUESTA_INCOMPLETA));
	}

	@Test
	void respuestaBloqueadaPorElFiltroDeContenido() {
		responder(200, respuestaChat("", "content_filter"));
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.CONTENIDO_FILTRADO));
	}

	// --- Errores de comunicación ---

	@ParameterizedTest(name = "HTTP {0} → {1}")
	@CsvSource({
			"400, PETICION_NO_VALIDA",
			"401, CLAVE_NO_VALIDA",
			"402, SIN_SALDO",
			"422, PETICION_NO_VALIDA",
			"429, LIMITE_PETICIONES",
			"500, SERVICIO_NO_DISPONIBLE",
			"503, SERVICIO_NO_DISPONIBLE"
	})
	void erroresHttpDocumentados(int estado, Motivo motivo) {
		responder(estado, "{\"error\": {\"message\": \"error simulado\"}}");
		assertThatThrownBy(() -> cliente().completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> {
					assertThat(e.getMotivo()).isEqualTo(motivo);
					assertThat(e.getMessage()).contains(String.valueOf(estado));
				});
	}

	@Test
	void tiempoAgotado() {
		respuesta.set(new Respuesta(200, respuestaChat("tarde", "stop"), 3000));
		assertThatThrownBy(() -> cliente(CLAVE, 1).completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.TIEMPO_AGOTADO));
	}

	@Test
	void servicioNoDisponible() throws IOException {
		int puertoLibre;
		try (ServerSocket socket = new ServerSocket(0)) {
			puertoLibre = socket.getLocalPort();
		}
		PropiedadesIa propiedades = new PropiedadesIa("http://127.0.0.1:" + puertoLibre + "/chat/completions",
				"deepseek-flash", CLAVE, 2, 600, "v2");
		ClienteDeepSeek cliente = new ClienteDeepSeek(propiedades, json, HttpClient.newHttpClient());

		assertThatThrownBy(() -> cliente.completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.SIN_CONEXION));
	}

	// --- Configuración ---

	@Test
	void sinClaveNoLlegaAHacerLaPeticion() {
		responder(200, respuestaChat("ok", "stop"));

		assertThatThrownBy(() -> cliente("", 5).completar(PETICION))
				.isInstanceOfSatisfying(ErrorServicioIa.class, e -> assertThat(e.getMotivo()).isEqualTo(Motivo.NO_CONFIGURADO));
		assertThat(peticiones.get()).isZero();
	}

	@Test
	void laClaveNoApareceAlMostrarLaConfiguracion() {
		PropiedadesIa propiedades = new PropiedadesIa("url", "deepseek-flash", "sk-secreta", 20, 600, "v2");
		assertThat(propiedades.toString()).doesNotContain("sk-secreta");
	}
}
