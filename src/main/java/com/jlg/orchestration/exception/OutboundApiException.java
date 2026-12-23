package com.jlg.orchestration.exception;

/**
 * Signals a failure when invoking a downstream REST service. Carries the HTTP
 * status code returned by the remote service so callers can propagate it.
 */
public class OutboundApiException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = -8033336466096351843L;

	private int statusCode;

	/** Raw error body returned by the downstream service; {@code null} when none was received. */
	private String responseBody;

	/** Content-Type of {@link #responseBody}; {@code null} when unknown. */
	private String responseContentType;

	/** @param paramString error message */
	public OutboundApiException(String paramString) {
		super(paramString);
	}

	/** @param statusCode HTTP status code returned by the downstream service */
	public OutboundApiException(String paramString, int statusCode) {
		super(paramString);
		this.statusCode = statusCode;
	}

	/**
	 * @param statusCode          HTTP status code returned by the downstream service
	 * @param responseBody        raw downstream error body, passed back to the caller as-is
	 * @param responseContentType Content-Type of the downstream error body
	 */
	public OutboundApiException(String paramString, int statusCode, String responseBody, String responseContentType) {
		super(paramString);
		this.statusCode = statusCode;
		this.responseBody = responseBody;
		this.responseContentType = responseContentType;
	}

	public OutboundApiException(String paramString, Throwable paramThrowable, int statusCode) {
		super(paramString, paramThrowable);
		this.statusCode = statusCode;
	}

	/** @param paramThrowable root cause when no HTTP status code is available */
	public OutboundApiException(String paramString, Throwable paramThrowable) {
		super(paramString, paramThrowable);
	}

	public int getStatusCode() {
		return statusCode;
	}

	public void setStatusCode(int statusCode) {
		this.statusCode = statusCode;
	}

	public String getResponseBody() {
		return responseBody;
	}

	public String getResponseContentType() {
		return responseContentType;
	}
}
