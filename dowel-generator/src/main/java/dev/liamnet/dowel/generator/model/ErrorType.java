package dev.liamnet.dowel.generator.model;

import java.util.List;

public record ErrorType(String typeName, String code, List<Param> params) {}
