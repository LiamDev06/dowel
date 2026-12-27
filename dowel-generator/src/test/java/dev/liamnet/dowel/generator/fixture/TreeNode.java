package dev.liamnet.dowel.generator.fixture;

import java.util.List;

public record TreeNode(String label, List<TreeNode> children) {}
