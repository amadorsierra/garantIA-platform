package es.uma.garantia.ia;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Configuración del servicio de IA (garantia.ia.* en application.yaml).
 *
 * La clave NUNCA se escribe en el código ni en el repositorio: se lee de la variable
 * de entorno DEEPSEEK_API_KEY. Sin clave, la búsqueda de casos similares funciona igual,
 * pero sin IA (ver CasosSimilaresService).
 *
 * @param url             endpoint de Chat Completions
 * @param modelo          deepseek-flash: el nombre deepseek-chat del ejemplo de clase se retiró el 24/07/2026
 * @param apiKey          clave del servicio, desde DEEPSEEK_API_KEY
 * @param timeoutSegundos tiempo máximo de espera de la respuesta
 * @param maxTokens       límite de tokens de la respuesta: acota el coste y la latencia
 * @param versionPrompt   v1 (inicial) o v2 (mejorado), para comparar los dos prompts
 */
@ConfigurationProperties(prefix = "garantia.ia")
public record PropiedadesIa(
		@DefaultValue("https://api.deepseek.com/chat/completions") String url,
		@DefaultValue("deepseek-flash") String modelo,
		@DefaultValue("") String apiKey,
		@DefaultValue("20") int timeoutSegundos,
		@DefaultValue("600") int maxTokens,
		@DefaultValue("v2") String versionPrompt) {

	public boolean tieneClave() {
		return apiKey != null && !apiKey.isBlank();
	}

	/** Nunca se muestra la clave, ni en los logs ni en los mensajes de error. */
	@Override
	public String toString() {
		return "PropiedadesIa[url=" + url + ", modelo=" + modelo + ", apiKey=" + (tieneClave() ? "****" : "(vacía)")
				+ ", timeoutSegundos=" + timeoutSegundos + ", maxTokens=" + maxTokens
				+ ", versionPrompt=" + versionPrompt + "]";
	}
}
