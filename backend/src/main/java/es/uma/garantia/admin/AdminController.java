package es.uma.garantia.admin;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

/**
 * Gestión de roles (HU-26 T5) y de cuentas bloqueadas por el Administrador.
 *
 * GET  /api/admin/usuarios                  · Lista de cuentas con su rol (ROLES_GESTIONAR)
 * PUT  /api/admin/usuarios/{id}/rol         · Cambia el rol: {"rol": "MODERADOR"} (ROLES_GESTIONAR)
 * GET  /api/admin/auditoria-roles           · Bitácora de cambios, del más reciente al más antiguo (AUDITORIA_CONSULTAR)
 * GET  /api/admin/bloqueos                  · Cuentas bloqueadas ahora por intentos fallidos (ROLES_GESTIONAR)
 * POST /api/admin/usuarios/{id}/desbloqueo  · Desbloquea la cuenta y pone a cero sus intentos (ROLES_GESTIONAR)
 * GET  /api/admin/eventos-seguridad         · Registro de intentos fallidos, bloqueos y desbloqueos (AUDITORIA_CONSULTAR)
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

	private final GestionRolesService gestionRoles;
	private final GestionBloqueosService gestionBloqueos;

	public AdminController(GestionRolesService gestionRoles, GestionBloqueosService gestionBloqueos) {
		this.gestionRoles = gestionRoles;
		this.gestionBloqueos = gestionBloqueos;
	}

	@GetMapping("/usuarios")
	public List<UsuarioAdminVista> usuarios() {
		return gestionRoles.listarUsuarios();
	}

	@PutMapping("/usuarios/{id}/rol")
	public UsuarioAdminVista cambiarRol(@PathVariable Long id, @Valid @RequestBody CambioRolRequest datos,
			Authentication autenticacion) {
		return UsuarioAdminVista.de(gestionRoles.cambiarRol(id, datos.rol(), autenticacion.getName()));
	}

	@GetMapping("/auditoria-roles")
	public List<AuditoriaRolVista> auditoria() {
		return gestionRoles.consultarAuditoria();
	}

	@GetMapping("/bloqueos")
	public List<EstadoBloqueoVista> cuentasBloqueadas() {
		return gestionBloqueos.listarBloqueadas();
	}

	@PostMapping("/usuarios/{id}/desbloqueo")
	public EstadoBloqueoVista desbloquear(@PathVariable Long id, Authentication autenticacion) {
		return gestionBloqueos.desbloquear(id, autenticacion.getName());
	}

	@GetMapping("/eventos-seguridad")
	public List<EventoSeguridadVista> eventosSeguridad() {
		return gestionBloqueos.consultarEventos();
	}
}
