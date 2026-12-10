package com.jeffrey.ems.dto;

import java.util.List;

public record MeResponse(String username, List<String> roles) {
}
