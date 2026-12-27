package dev.liamnet.dowel.generator.fixture;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record Containers(List<Address> addresses, Optional<Address> maybe, Map<String, Address> byId, String[] names) {}
