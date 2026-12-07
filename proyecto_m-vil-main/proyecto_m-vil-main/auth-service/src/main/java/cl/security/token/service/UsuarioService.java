package cl.security.token.service;

import cl.security.token.dto.*;
import cl.security.token.model.Usuario;
import cl.security.token.repository.UsuarioRepository;
import cl.security.token.repository.RecuperacionContrasenaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final RecuperacionContrasenaRepository recuperacionRepository;
    private final PasswordEncoder passwordEncoder;
    private final CorreoService correoService;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void crearUsuario(CrearUsuarioRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        String rut = normalizarRut(request.rut());

        if (usuarioRepository.existsByCorreo(correo)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El correo ya esta registrado"
            );
        }

        if (usuarioRepository.existsByRut(rut)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El RUT ya esta registrado"
            );
        }

        if (!"OBSERVADOR".equals(request.rol())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Rol no permitido"
            );
        }

        String temporal = generarContrasenaTemporal();

        Usuario usuario = Usuario.builder()
            .rut(rut)
            .nombres(request.nombres().trim())
            .apellidos(request.apellidos().trim())
            .correo(correo)
            .telefono(request.telefono())
            .direccion(request.direccion().trim())
            .contrasena(passwordEncoder.encode(temporal))
            .rol("OBSERVADOR")
            .activo(true)
            .cambioContrasenaPendiente(true)
            .versionToken(0L)
            .build();

        usuarioRepository.saveAndFlush(usuario);
        correoService.enviarContrasenaTemporal(correo, temporal);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarUsuarios() {
        return usuarioRepository.findByRol("OBSERVADOR");
    }

    @Transactional
    public void actualizarUsuario(Long id, ActualizarUsuarioRequest request) {
        Usuario usuario = obtenerObservador(id);
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        String rut = normalizarRut(request.rut());

        if (usuarioRepository.existsByCorreoAndIdNot(correo, id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El correo ya esta registrado"
            );
        }

        if (usuarioRepository.existsByRutAndIdNot(rut, id)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "El RUT ya esta registrado"
            );
        }

        if (!usuario.getCorreo().equals(correo)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "No se permite cambiar el correo por ahora"
            );
        }

        usuario.setRut(rut);
        usuario.setNombres(request.nombres().trim());
        usuario.setApellidos(request.apellidos().trim());
        usuario.setTelefono(request.telefono());
        usuario.setDireccion(request.direccion().trim());

        usuarioRepository.save(usuario);
    }

    @Transactional
    public void cambiarEstado(Long id, boolean activo) {
        Usuario usuario = obtenerObservador(id);

        if (usuario.isActivo() == activo) {
            return;
        }

        usuario.setActivo(activo);
        usuario.incrementarVersionToken();

        var recuperaciones = recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(usuario.getId());

        recuperaciones.forEach(r -> r.setUtilizado(true));

        recuperacionRepository.saveAll(recuperaciones);
        usuarioRepository.save(usuario);
    }

    private Usuario obtenerObservador(Long id) {
        Usuario usuario = usuarioRepository.buscarIdConBloqueo(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Usuario no encontrado"
            ));

        if (!"OBSERVADOR".equals(usuario.getRol())) {
            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN, "Usuario no permitido"
            );
        }

        return usuario;
    }

    private String generarContrasenaTemporal() {
        String mayusculas = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
        String minusculas = "abcdefghijklmnopqrstuvwxyz";
        String numeros = "0123456789";
        String especiales = "!@#$%&*";
        String caracteres = mayusculas + minusculas + numeros + especiales;

        StringBuilder clave = new StringBuilder();

        clave.append(mayusculas.charAt(random.nextInt(mayusculas.length())));
        clave.append(minusculas.charAt(random.nextInt(minusculas.length())));
        clave.append(numeros.charAt(random.nextInt(numeros.length())));
        clave.append(especiales.charAt(random.nextInt(especiales.length())));

        while (clave.length() < 16) {
            clave.append(caracteres.charAt(random.nextInt(caracteres.length())));
        }

        for (int i = clave.length() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char temporal = clave.charAt(i);
            clave.setCharAt(i, clave.charAt(j));
            clave.setCharAt(j, temporal);
        }

        return clave.toString();
    }

    private String normalizarRut(String rut) {
        String limpio = rut.replace(".", "")
            .replace("-", "")
            .trim()
            .toUpperCase(Locale.ROOT);

        if (!limpio.matches("[0-9]{7,8}[0-9K]")) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "RUT no valido"
            );
        }

        String cuerpo = limpio.substring(0, limpio.length() - 1);
        char digito = limpio.charAt(limpio.length() - 1);

        int suma = 0;
        int factor = 2;

        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }

        int resultado = 11 - suma % 11;

        char esperado = resultado == 11 ? '0'
            : resultado == 10 ? 'K'
            : Character.forDigit(resultado, 10);

        if (digito != esperado) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "RUT no valido"
            );
        }

        return Integer.parseInt(cuerpo) + "-" + digito;
    }
}