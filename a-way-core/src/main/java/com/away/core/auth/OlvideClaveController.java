package com.away.core.auth;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class OlvideClaveController {

    private final OlvideClaveService olvideClave;

    public OlvideClaveController(OlvideClaveService olvideClave) {
        this.olvideClave = olvideClave;
    }

    @PostMapping("/olvide-clave")
    public Map<String, String> pedir(@RequestBody OlvideClaveRequest request, HttpServletRequest httpRequest) {
        String identificador = request == null ? "" : request.getIdentificador();
        return olvideClave.pedir(identificador, ip(httpRequest));
    }

    private String ip(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public static class OlvideClaveRequest {
        private String identificador;

        public String getIdentificador() {
            return identificador;
        }

        public void setIdentificador(String identificador) {
            this.identificador = identificador;
        }
    }
}
