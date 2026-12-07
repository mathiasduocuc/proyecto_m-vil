package cl.security.token.model;

import jakarta.persistence.*;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, length = 12)
    private String rut;

    @Column(length = 100)
    private String nombres;

    @Column(length = 100)
    private String apellidos;

    @Column(unique = true, nullable = false)
    private String correo;

    @Column(length = 20)
    private String telefono;

    @Column(length = 255)
    private String direccion;

    @JsonIgnore
    @ToString.Exclude
    @Column(nullable = false)
    private String contrasena;

    @Column(nullable = false)
    private String rol;

    @Column(nullable = false)
    @Builder.Default
    private boolean activo = true;

    @Column(name = "cambio_contrasena_pendiente", nullable = false)
    @Builder.Default
    private boolean cambioContrasenaPendiente = false;

    @JsonIgnore
    @Column(name = "version_token", nullable = false)
    @Builder.Default
    private Long versionToken = 0L;

    public void incrementarVersionToken() {
        this.versionToken++;
    }

    @JsonIgnore
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol));
    }

    @JsonIgnore
    @Override
    public String getPassword() {
        return contrasena;
    }

    @JsonIgnore
    @Override
    public String getUsername() {
        return correo;
    }

    @JsonIgnore
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @JsonIgnore
    @Override
    public boolean isEnabled() {
        return activo;
    }
}