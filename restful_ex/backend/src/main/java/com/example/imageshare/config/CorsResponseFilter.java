package com.example.imageshare.config;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.io.IOException;

@Provider
public class CorsResponseFilter implements ContainerResponseFilter {

    @Override
    public void filter(ContainerRequestContext req, ContainerResponseContext res) throws IOException {
        System.out.println("[Cors-RES] " + req.getMethod() + " " + req.getUriInfo().getPath() + " status=" + res.getStatus());
        if (!res.getHeaders().containsKey("Access-Control-Allow-Origin")) {
            String origin = req.getHeaderString("Origin");
            res.getHeaders().add("Access-Control-Allow-Origin", origin != null ? origin : "*");
        }
        res.getHeaders().add("Access-Control-Allow-Headers", "origin, content-type, accept, authorization");
        res.getHeaders().add("Access-Control-Allow-Credentials", "true");
        res.getHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS, HEAD");
    }
}
