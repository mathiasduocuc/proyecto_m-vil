package cl.security.token.service;

import cl.security.token.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;

    @Override
    public UserDetails loadUserByUsername(String correo) throws UsernameNotFoundException {
        if (correo == null || correo.isBlank()) {
            throw new UsernameNotFoundException("Usuario no encontrado");
        }

        String correoNormalizado = correo.trim().toLowerCase(Locale.ROOT);

        return usuarioRepository.findByCorreo(correoNormalizado)
            .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
    }
}