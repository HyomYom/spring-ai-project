package com.arbeitslose.msa.lesson.global.exception;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import org.springframework.http.HttpStatus;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class DomainException extends RuntimeException {

  HttpStatus httpStatus;
  String code;

  public DomainException(DomainExceptionCode exceptionCode) {
    super(exceptionCode.getMessage());
    this.httpStatus = exceptionCode.getHttpStatus();
    this.code = exceptionCode.name();
  }

}
