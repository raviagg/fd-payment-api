package com.fd.payment.interfaces.ports

/** Port for validating domain models before processing. */
trait Validator[T] {
  /**
    * Validate a model instance.
    *
    * @param v model to validate
    * @return Right(()) if valid or Left(error) if invalid
    */
  def validate(v: T): Either[Throwable, Unit]
}
