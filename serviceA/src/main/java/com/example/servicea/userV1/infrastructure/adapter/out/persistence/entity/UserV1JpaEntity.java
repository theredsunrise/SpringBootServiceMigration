package com.example.servicea.userV1.infrastructure.adapter.out.persistence.entity;

import com.example.servicea.auth.domain.Role;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity(name = "UserV1")
@Table(name = "users_v1")
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(of = "id")
public class UserV1JpaEntity {
    @Id
    @NonNull
    private UUID id;
    private String username;
    private String name;
    private String password;
    @Enumerated(EnumType.STRING)
    private Role role;
    @Column(name = "created_at")
    private Instant createdAt;
    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    private Long version;
}
