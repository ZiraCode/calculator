package com.ziracode.calculator.engine

enum class CalcError { SYNTAX, MATH, OVERFLOW }

class CalcException(val error: CalcError) : RuntimeException(error.name)
