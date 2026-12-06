package models

import munit.FunSuite

class ParserSuite extends FunSuite {

  test("100: valid header parses") { ??? }
  test("100: wrong field count is rejected") { ??? }
  test("100: unparseable datetime is rejected") { ??? }

  test("200: valid record parses and carries nmi and intervalLength") { ??? }
  test("200: wrong field count is rejected") { ??? }
  test("200: bad intervalLength inputs are rejected") { ??? }
  test("200: empty mdmDataStreamingIdentifier parses as None") { ??? }
  test("200: wmpty meterSerialNumber parses as None") { ??? }
  test("200: unparseable nextScheduledReadDate is rejected") { ??? }

  test("300: 300 with no 200 contextx is rejected") { ??? }
  test(s"300: (1440 / n) values parse under a n-minute 200") { ??? }
  test("300: one value too few is rejected") { ???}
  test("300: one value too many is rejected") { ??? }
  test("300: 48 values under a 15-minute 200 is rejected") { ??? }
  test("300: non-numeric interval value is rejected") { ??? }
  test("300: negative interval value is accepted") { ??? } // ???
  test("300: unparseable intervalDate is rejected") { ??? }
  test("300: empty msatsLoadDateTime parses as None") { ??? }
  test("300: empty updateDateTime parses as None") { ??? }
  test("300: present-but-malformed msatsLoadDateTime is rejected") { ??? }
  test("300: empty reasonCode and reasonDescription parse as None") { ??? }

  test("400: valid record parses") { ??? }
  test("400: wrong field count is rejected") { ??? }
  test("400: non-numeric reasonCode is rejected") { ??? }
  test("400: empty reasonCode parses as None") { ??? }

  test("500: valid record parses") { ??? }
  test("500: wrong field count is rejected") { ??? }
  test("500: empty transCode is rejected") { ??? }
  test("500: multi-char transCode is rejected") { ??? }
  test("500: empty indexRead parses as None") { ??? }

  test("900: parses") { ??? }
  test("unknown record indicator is rejected") { ??? }
  test("empty line is rejected") { ??? }
}
