package utils

import scala.io.{Codec, Source}
import scala.util.Using

object Utils {

  def splitByComma(line: String): List[String] = line.split(",", -1).toList

  def withRows[A](file: String)(f: Iterator[List[String]] => A): A =
    Using.resource(Source.fromFile(file)(using Codec.UTF8)) { src =>
      f(src.getLines().map(splitByComma))
    }

  def parseStringToOption(s: String): Option[String] = if s == "" then None else Some(s)

  def toOptionalEither[E, A, B](opt: Option[A])(f: A => Either[E, B]): Either[E, Option[B]] =
    opt.fold[Either[E, Option[B]]](Right(None)) { elem =>
      f(elem).map(Some(_))
    }
    

}
