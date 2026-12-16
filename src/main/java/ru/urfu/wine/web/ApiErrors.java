package ru.urfu.wine.web;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import ru.urfu.wine.service.NotFoundException;

import java.util.Objects;

@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail notFound(NotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badRequest(IllegalArgumentException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidFields(MethodArgumentNotValidException error) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Проверьте поля запроса");
        problem.setProperty("errors", error.getFieldErrors().stream()
                .map(field -> new FieldProblem(field.getField(), field.getDefaultMessage()))
                .toList());
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail conflict(DataIntegrityViolationException error) {
        String message = "Запись нарушает ограничение базы данных";
        if (error.getCause() instanceof ConstraintViolationException violation
                && Objects.equals(violation.getConstraintName(), "uq_purchase_bottle")) {
            message = "Эта бутылка уже куплена";
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, message);
    }

    private record FieldProblem(String field, String message) {}
}
