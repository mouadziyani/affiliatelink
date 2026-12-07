package ma.youcode.affiliatelink.security.entity;

import jakarta.persistence.*;
import lombok.*;
import ma.youcode.affiliatelink.security.enums.Role;

@Entity
@Table(name = "security_users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserAccount {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true, nullable = false)
    private String email;
    @Column(nullable = false)
    private String password;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
    @Column(name = "profile_id")
    private Long profileId;
}
