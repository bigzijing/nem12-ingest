package utils

object Utils {

  def splitByComma(line: String): List[String] = line.split(",", -1).toList

  def loadTextFile(file: String) =
    scala.io.Source.fromFile(file).getLines()
      .map(splitByComma)
}
