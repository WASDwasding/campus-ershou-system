package com.campus.ershou.auth.dto;

import java.util.List;

public record ImportWhitelistRequest(List<WhitelistEntry> entries) {
}
