package es.uma.garantia.ia;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import es.uma.garantia.ia.ErrorServicioIa.Motivo;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Cliente de la API de Chat Completions de DeepSeek (P11).
 *
 * POST https://api.deepseek.com/chat/completions
 * Authorization: Bearer DEEPSEEK_API_KEY
 *
 * Una petición, una respuesta (sin streaming). Usa el HttpClient del JDK para no añadir
 * dependencias. Todo lo que no sea un texto utilizable se convierte en ErrorServicioIa,
 * separando los fallos de comunicación de los de contenido.
 */
public class ClienteDeepSeek implements ProveedorIa {

	private static final Logger log = LoggerFactory.getLogger(ClienteDeepSeek.class);

	/** Temperatura baja: queremos respuestas estables, no creativas. */
	static final double TEMPERATURA = 0.2;

	private final PropiedadesIa propiedades;
	private final JsonMapper json;
	private final HttpClient http;

	public ClienteDeepSeek(PropiedadesIa propiedades, JsonMapper json, HttpClient http) {
		this.propiedades = propiedades;
		this.json = json;
		this.http = http;
	}

	@Override
	public String completar(PeticionIa peticion) {
		if (!propiedades.tieneClave()) {
			throw new ErrorServicioIa(Motivo.NO_CONFIGURADO, "No hay clave de DeepSeek configurada (DEEPSEEK_API_KEY)");
		}

		HttpRequest solicitud = HttpRequest.newBuilder(URI.create(propiedades.url()))
				.timeout(Duration.ofSeconds(propiedades.timeoutSegundos()))
				.header("Authorization", "Bearer " + propiedades.apiKey())
				.header("Content-Type", "application/json")
				.header("Accept", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(cuerpo(peticion), StandardCharsets.UTF_8))
				.build();

		long inicio = System.nanoTime();
		HttpResponse<String> respuesta = enviar(solicitud);
		long milisegundos = (System.nanoTime() - inicio) / 1_000_000;

		comprobarEstado(respuesta.statusCode(), respuesta.body());
		RespuestaChat chat = leer(respuesta.body());
		String contenido = extraerContenido(chat);

		if (chat.usage() != null) {
			log.info("DeepSeek respondió en {} ms ({} tokens de entrada, {} de salida)", milisegundos,
					chat.usage().prompt_tokens(), chat.usage().completion_tokens());
		}
		return contenido;
	}

	/** Cuerpo JSON de la petición. Se desactiva el modo de razonamiento: más rápido y barato para esta tarea. */
	String cuerpo(PeticionIa peticion) {
		Map<String, Object> cuerpo = new LinkedHashMap<>();
		cuerpo.put("model", propiedades.modelo());
		cuerpo.put("messages", List.of(
				Map.of("role", "system", "content", peticion.instrucciones()),
				Map.of("role", "user", "content", peticion.contenido())));
		cuerpo.put("thinking", Map.of("type", "disabled"));
		cuerpo.put("temperature", TEMPERATURA);
		cuerpo.put("max_tokens", propiedades.maxTokens());
		cuerpo.put("stream", false);
		if (peticion.salidaJson()) {
			cuerpo.put("response_format", Map.of("type", "json_object"));
		}
		return json.writeValueAsString(cuerpo);
	}

	private HttpResponse<String> enviar(HttpRequest solicitud) {
		try {
			return http.send(solicitud, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
		} catch (HttpTimeoutException e) {
			throw new ErrorServicioIa(Motivo.TIEMPO_AGOTADO,
					"DeepSeek no respondió en " + propiedades.timeoutSegundos() + " segundos", e);
		} catch (IOException e) {
			throw new ErrorServicioIa(Motivo.SIN_CONEXION, "No se pudo conectar con DeepSeek: " + e.getMessage(), e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new ErrorServicioIa(Motivo.SIN_CONEXION, "Se interrumpió la llamada a DeepSeek", e);
		}
	}

	/** Códigos de error documentados por DeepSeek: 400, 401, 402, 422, 429, 500 y 503. */
	private static void comprobarEstado(int estado, String cuerpo) {
		if (estado >= 200 && estado < 300) {
			return;
		}
		Motivo motivo = switch (estado) {
			case 401 -> Motivo.CLAVE_NO_VALIDA;
			case 402 -> Motivo.SIN_SALDO;
			case 429 -> Motivo.LIMITE_PETICIONES;
			case 400, 422 -> Motivo.PETICION_NO_VALIDA;
			default -> estado >= 500 ? Motivo.SERVICIO_NO_DISPONIBLE : Motivo.RESPUESTA_INESPERADA;
		};
		// Solo el principio del cuerpo: es el mensaje de error del servicio, no datos del usuario
		String detalle = cuerpo == null ? "" : cuerpo.substring(0, Math.min(cuerpo.length(), 200));
		throw new ErrorServicioIa(motivo, "DeepSeek devolvió HTTP " + estado + " " + detalle);
	}

	private RespuestaChat leer(String cuerpo) {
		if (cuerpo == null || cuerpo.isBlank()) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA, "DeepSeek devolvió una respuesta vacía");
		}
		try {
			return json.readValue(cuerpo, RespuestaChat.class);
		} catch (JacksonException e) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA, "La respuesta de DeepSeek no es un JSON válido", e);
		}
	}

	/** Comprueba la estructura choices[0].message.content y el motivo de fin. */
	private static String extraerContenido(RespuestaChat chat) {
		if (chat.choices() == null || chat.choices().isEmpty() || chat.choices().get(0) == null) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA, "La respuesta de DeepSeek no trae ninguna opción");
		}
		Opcion opcion = chat.choices().get(0);
		if ("length".equals(opcion.finish_reason())) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INCOMPLETA, "La respuesta se cortó por el límite de tokens");
		}
		if ("content_filter".equals(opcion.finish_reason())) {
			throw new ErrorServicioIa(Motivo.CONTENIDO_FILTRADO, "El filtro de contenido de DeepSeek bloqueó la respuesta");
		}
		String contenido = opcion.message() == null ? null : opcion.message().content();
		// En modo JSON, si el modelo no genera un JSON válido, DeepSeek devuelve espacios en blanco
		if (contenido == null || contenido.isBlank()) {
			throw new ErrorServicioIa(Motivo.RESPUESTA_INESPERADA,
					"DeepSeek devolvió un contenido vacío (finish_reason: " + opcion.finish_reason() + ")");
		}
		return contenido.strip();
	}

	// Solo los campos que se usan; el resto de la respuesta se ignora

	@JsonIgnoreProperties(ignoreUnknown = true)
	record RespuestaChat(List<Opcion> choices, Uso usage) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Opcion(Mensaje message, String finish_reason) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Mensaje(String role, String content) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Uso(Integer prompt_tokens, Integer completion_tokens) {
	}
}
