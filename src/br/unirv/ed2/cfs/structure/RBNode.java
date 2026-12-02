package br.unirv.ed2.cfs.structure;

import br.unirv.ed2.cfs.model.ProcessInfo;

public class RBNode {

    long key;
    ProcessInfo process;
    NodeColor color;
    RBNode left;
    RBNode right;
    RBNode parent;

    RBNode() {
        this.key = -1L;
        this.process = null;
        this.color = NodeColor.BLACK;
        this.left = this;
        this.right = this;
        this.parent = this;
    }

    public RBNode(ProcessInfo process, RBNode nil) {
        this.key = process.getVruntime();
        this.process = process;
        this.color = NodeColor.RED;
        this.left = nil;
        this.right = nil;
        this.parent = nil;
    }

    public long getKey() {
        return key;
    }

    public ProcessInfo getProcess() {
        return process;
    }

    public NodeColor getColor() {
        return color;
    }

    public RBNode getLeft() {
        return left;
    }

    public RBNode getRight() {
        return right;
    }

    public RBNode getParent() {
        return parent;
    }

    public boolean isRed() {
        return color == NodeColor.RED;
    }

    public boolean isBlack() {
        return color == NodeColor.BLACK;
    }
}
