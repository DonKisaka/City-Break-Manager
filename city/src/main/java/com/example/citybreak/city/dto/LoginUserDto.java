package com.example.citybreak.city.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginUserDto (
        @NotBlank
        @Email(message = "Email should be valid")
        String email,

        @NotBlank
        String password
){}
