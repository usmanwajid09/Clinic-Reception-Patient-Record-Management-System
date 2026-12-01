package com.clinic.validation;

/**
 * Generic domain validator contract (Interface Segregation & Open/Closed Principles).
 */
@FunctionalInterface
public interface IValidator<T> {
    void validate(T target) throws ValidationException;
}
