package utils

object Utils {

  def splitByComma(line: String): List[String] = line.split(",", -1).toList

  def loadTextFile(file: String) =
    scala.io.Source.fromFile(file).getLines()
      .map(splitByComma)

  def parseStringToOption(s: String): Option[String] = if s == "" then None else Some(s)

  def toOptionalEither[E, A, B](opt: Option[A])(f: A => Either[E, B]): Either[E, Option[B]] =
    opt.fold[Either[E, Option[B]]](Right(None)) { elem =>
      f(elem).map(Some(_))
    }

}
