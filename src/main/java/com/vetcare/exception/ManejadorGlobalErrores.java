package com.vetcare.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Manejo centralizado de excepciones (RNF-06): la persona usuaria nunca ve trazas técnicas.
 * El detalle técnico solo queda en el registro del servidor.
 */
@ControllerAdvice
public class ManejadorGlobalErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorGlobalErrores.class);

    @ExceptionHandler({RecursoNoEncontradoException.class, MethodArgumentTypeMismatchException.class,
            NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class})
    public String noEncontrado(Exception ex, Model model, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        model.addAttribute("detalle", ex instanceof RecursoNoEncontradoException ? ex.getMessage()
                : "La dirección solicitada no es válida.");
        return "error/404";
    }

    @ExceptionHandler(AccessDeniedException.class)
    public String accesoDenegado(Model model, HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        return "error/403";
    }

    /** RNF-04: si la base de datos no responde, se muestra un mensaje amigable sin detener la aplicación. */
    @ExceptionHandler(DataAccessException.class)
    public String errorBaseDatos(DataAccessException ex, Model model, HttpServletResponse response) {
        log.error("Error de acceso a datos", ex);
        response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        model.addAttribute("detalle", "No fue posible comunicarse con la base de datos. Intente de nuevo en unos minutos.");
        return "error/500";
    }

    @ExceptionHandler(Exception.class)
    public String errorGeneral(Exception ex, Model model, HttpServletResponse response) {
        log.error("Error no controlado", ex);
        response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        model.addAttribute("detalle", "Ocurrió un problema inesperado. Si se repite, avise a la administración.");
        return "error/500";
    }
}
