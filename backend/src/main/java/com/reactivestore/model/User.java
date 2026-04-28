package com.reactivestore.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("users")
public class User {

    @Id
    private Long id;

    private String username;

    private String password;

    private String email;

    @Column("full_name")
    private String fullName;

    @Builder.Default
    private String role = UserRole.CUSTOMER.name();

    @Builder.Default
    private Boolean active = true;

    @Column("reset_token")
    private String resetToken;

    @Column("reset_token_expiry")
    private LocalDateTime resetTokenExpiry;

    @CreatedDate
    @Column("created_at")
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column("updated_at")
    private LocalDateTime updatedAt;
}
