package com.example.imageshare.exception;

import com.example.imageshare.dto.ErrorResponse;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class BusinessExceptionMapper implements ExceptionMapper<BusinessException> {

    @Override
    public Response toResponse(BusinessException exception) {
        ErrorResponse body = new ErrorResponse(exception.getStatus(), exception.getMessage());
        return Response.status(exception.getStatus())
                .entity(body)
                .type("application/json")
                .build();
    }
}
