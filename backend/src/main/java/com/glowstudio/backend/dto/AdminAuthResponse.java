package com.glowstudio.backend.dto;

import com.glowstudio.backend.model.AdminRole;

public record AdminAuthResponse(

        String id,

        String name,

        String email,

        AdminRole role,

        boolean authenticated

) {
}