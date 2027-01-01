package es.uma.garantia.seguridad;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Control de acceso a los endpoints (HU-26 T4).
 * Las reglas son las de la matriz de docs/hu-26/T2-matriz-permisos.md.
 *
 * - Autenticación HTTP Basic con el correo y la contraseña, sin sesión en el servidor.
 * - Se comprueba por permiso, no por rol.
 * - Lo que no aparece en la lista exige haber iniciado sesión (denegar por defecto).
 * - @EnableMethodSecurity activa además las comprobaciones @PreAuthorize de los servicios (HU-26 T5).
 * - Cada intento de inicio de sesión pasa por AutenticacionConBloqueo, que cuenta los fallos
 *   y bloquea la cuenta tras demasiados intentos (ver BloqueoCuentasService).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain filtroSeguridad(HttpSecurity http, RespuestasSeguridad respuestas,
			UsuarioDetailsService usuariosDetalles, PasswordEncoder passwordEncoder,
			BloqueoCuentasService bloqueoCuentas) throws Exception {
		// Comprueba correo y contraseña con BCrypt; si la cuenta está bloqueada lanza LockedException
		DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(usuariosDetalles);
		proveedor.setPasswordEncoder(passwordEncoder);

		http
				.authenticationManager(new AutenticacionConBloqueo(proveedor, bloqueoCuentas))
				// API sin sesión ni cookies: no hace falta protección CSRF
				.csrf(AbstractHttpConfigurer::disable)
				.sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.httpBasic(basic -> basic.authenticationEntryPoint(respuestas.sinSesion()))
				.exceptionHandling(errores -> errores
						.authenticationEntryPoint(respuestas.sinSesion())
						.accessDeniedHandler(respuestas.accesoDenegado()))
				.authorizeHttpRequests(peticiones -> peticiones
						.requestMatchers(HttpMethod.POST, "/api/auth/registro").permitAll()
						.requestMatchers("/error").permitAll()
						.requestMatchers("/api/casos/**").hasAuthority(Permiso.CASOS_LEER.name())
						.requestMatchers("/api/privacidad/**").hasAuthority(Permiso.CASOS_PUBLICAR.name())
						.requestMatchers("/api/admin/auditoria-roles").hasAuthority(Permiso.AUDITORIA_CONSULTAR.name())
						.requestMatchers("/api/admin/**").hasAuthority(Permiso.ROLES_GESTIONAR.name())
						.anyRequest().authenticated());

		return http.build();
	}
}
