package com.jpolanco.franchiseapi.exception;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

	private int status;
	private String error;
	private String message;
	private String path;
	private List<FieldErrorDetail> fieldErrors;

	@Data
	@NoArgsConstructor
	@AllArgsConstructor
	public static class FieldErrorDetail {

		private String field;
		private String message;
	}
}
