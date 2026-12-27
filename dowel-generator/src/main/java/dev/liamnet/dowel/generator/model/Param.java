package dev.liamnet.dowel.generator.model;

import java.lang.reflect.Type;

public record Param(String name, Type type, boolean required) {}
