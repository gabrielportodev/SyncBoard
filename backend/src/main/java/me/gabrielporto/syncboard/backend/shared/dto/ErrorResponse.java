package me.gabrielporto.syncboard.backend.shared.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(String message, List<FieldErrorResponse> errors) {

}
