package com.example.imageshare.exception;

import com.example.imageshare.dto.ErrorResponse;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class GenericExceptionMapper implements ExceptionMapper<Exception> {

    @Override
    public Response toResponse(Exception exception) {
        ErrorResponse body = new ErrorResponse(500, "internal server error");
        return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(body)
                .type("application/json")
                .build();
    }
}
