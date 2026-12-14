package es.uma.garantia.ia;

import java.net.http.HttpClient;
import java.time.Duration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.json.JsonMapper;

/** Crea el cliente del servicio de IA con la configuración de garantia.ia.* */
@Configuration
@EnableConfigurationProperties(PropiedadesIa.class)
public class ConfiguracionIa {

	private static final Logger log = LoggerFactory.getLogger(ConfiguracionIa.class);

	@Bean
	ProveedorIa proveedorIa(PropiedadesIa propiedades, JsonMapper json) {
		if (!propiedades.tieneClave()) {
			log.warn("Sin DEEPSEEK_API_KEY: la búsqueda de casos similares funcionará sin IA");
		}
		HttpClient http = HttpClient.newBuilder()
				.connectTimeout(Duration.ofSeconds(10))
				.build();
		return new ClienteDeepSeek(propiedades, json, http);
	}
}
