package br.unirv.ed2.cfs.structure;

import br.unirv.ed2.cfs.model.OperationTrace;
import br.unirv.ed2.cfs.model.OperationTrace.Category;
import br.unirv.ed2.cfs.model.ProcessInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class RedBlackTree {

    public static class SearchResult {
        private final ProcessInfo process;
        private final RBNode node;
        private final List<RBNode> path;
        private final int comparisons;

        public SearchResult(ProcessInfo process, RBNode node, List<RBNode> path, int comparisons) {
            this.process = process;
            this.node = node;
            this.path = Collections.unmodifiableList(path);
            this.comparisons = comparisons;
        }

        public boolean isFound() {
            return process != null;
        }

        public ProcessInfo getProcess() {
            return process;
        }

        public RBNode getNode() {
            return node;
        }

        public List<RBNode> getPath() {
            return path;
        }

        public int getComparisons() {
            return comparisons;
        }
    }

    public static class ValidationResult {
        private final boolean valid;
        private final int blackHeight;
        private final int nodeCount;
        private final int treeHeight;
        private final String details;

        public ValidationResult(boolean valid, int blackHeight, int nodeCount, int treeHeight, String details) {
            this.valid = valid;
            this.blackHeight = blackHeight;
            this.nodeCount = nodeCount;
            this.treeHeight = treeHeight;
            this.details = details;
        }

        public boolean isValid() {
            return valid;
        }

        public int getBlackHeight() {
            return blackHeight;
        }

        public int getNodeCount() {
            return nodeCount;
        }

        public int getTreeHeight() {
            return treeHeight;
        }

        public String getDetails() {
            return details;
        }
    }

    private final RBNode nil;
    private RBNode root;
    private int size;

    private int rotationCount;
    private int recolorCount;
    private int doubleBlackCount;

    private Consumer<OperationTrace> traceListener;

    public RedBlackTree() {
        this.nil = new RBNode();
        this.root = this.nil;
        this.size = 0;
    }

    public void setTraceListener(Consumer<OperationTrace> traceListener) {
        this.traceListener = traceListener;
    }

    private void emitTrace(Category category, String message) {
        if (traceListener != null) {
            traceListener.accept(new OperationTrace(category, message));
        }
    }

    public RBNode getNil() {
        return nil;
    }

    public RBNode getRoot() {
        return root;
    }

    public boolean isEmpty() {
        return root == nil;
    }

    public int size() {
        return size;
    }

    public int getRotationCount() {
        return rotationCount;
    }

    public int getRecolorCount() {
        return recolorCount;
    }

    public int getDoubleBlackCount() {
        return doubleBlackCount;
    }

    public void clear() {
        this.root = nil;
        this.size = 0;
        this.nil.parent = nil;
        this.nil.left = nil;
        this.nil.right = nil;
        this.nil.color = NodeColor.BLACK;
        this.rotationCount = 0;
        this.recolorCount = 0;
        this.doubleBlackCount = 0;
    }

    public void insert(ProcessInfo process) {
        if (process == null) {
            throw new IllegalArgumentException("Processo não pode ser nulo.");
        }
        if (findNodeByPid(root, process.getPid()) != nil) {
            throw new IllegalArgumentException(
                    "Já existe um processo na árvore com PID=" + process.getPid() + ".");
        }

        long key = process.getVruntime();
        RBNode y = nil;
        RBNode x = root;

        while (x != nil) {
            y = x;
            if (key == x.key) {
                throw new IllegalArgumentException(
                        "Chave vruntime=" + key + "ms já existe na árvore (PID=" + x.process.getPid() + ").");
            } else if (key < x.key) {
                x = x.left;
            } else {
                x = x.right;
            }
        }

        RBNode z = new RBNode(process, nil);
        z.parent = y;

        if (y == nil) {
            root = z;
        } else if (z.key < y.key) {
            y.left = z;
        } else {
            y.right = z;
        }

        size++;
        emitTrace(Category.INSERT,
                String.format("Inserido nó VERMELHO [vruntime=%dms, PID=%d (%s)].",
                        z.key, process.getPid(), process.getName()));

        insertFixup(z);
    }

    private void insertFixup(RBNode z) {
        while (z.parent.color == NodeColor.RED) {
            if (z.parent == z.parent.parent.left) {
                RBNode uncle = z.parent.parent.right;
                if (uncle.color == NodeColor.RED) {

                    z.parent.color = NodeColor.BLACK;
                    uncle.color = NodeColor.BLACK;
                    z.parent.parent.color = NodeColor.RED;
                    recolorCount += 3;
                    emitTrace(Category.RECOLOR,
                            String.format("Inserção Caso 1 (Tio Vermelho vruntime=%s): pai(%dms)=PRETO, tio=PRETO, avô(%dms)=VERMELHO.",
                                    uncle == nil ? "NIL" : uncle.key + "ms", z.parent.key, z.parent.parent.key));
                    z = z.parent.parent;
                } else {
                    if (z == z.parent.right) {

                        emitTrace(Category.ROTATION,
                                String.format("Inserção Caso 2 (Tio Preto, nó à direita): preparando rotação à esquerda no pai vruntime=%dms.",
                                        z.parent.key));
                        z = z.parent;
                        leftRotate(z);
                    }

                    z.parent.color = NodeColor.BLACK;
                    z.parent.parent.color = NodeColor.RED;
                    recolorCount += 2;
                    emitTrace(Category.RECOLOR,
                            String.format("Inserção Caso 3 (Tio Preto): pai(%dms)=PRETO, avô(%dms)=VERMELHO.",
                                    z.parent.key, z.parent.parent.key));
                    rightRotate(z.parent.parent);
                }
            } else {

                RBNode uncle = z.parent.parent.left;
                if (uncle.color == NodeColor.RED) {
                    z.parent.color = NodeColor.BLACK;
                    uncle.color = NodeColor.BLACK;
                    z.parent.parent.color = NodeColor.RED;
                    recolorCount += 3;
                    emitTrace(Category.RECOLOR,
                            String.format("Inserção Caso 1 espelhado (Tio Vermelho vruntime=%s): pai(%dms)=PRETO, tio=PRETO, avô(%dms)=VERMELHO.",
                                    uncle == nil ? "NIL" : uncle.key + "ms", z.parent.key, z.parent.parent.key));
                    z = z.parent.parent;
                } else {
                    if (z == z.parent.left) {
                        emitTrace(Category.ROTATION,
                                String.format("Inserção Caso 2 espelhado (Tio Preto, nó à esquerda): preparando rotação à direita no pai vruntime=%dms.",
                                        z.parent.key));
                        z = z.parent;
                        rightRotate(z);
                    }
                    z.parent.color = NodeColor.BLACK;
                    z.parent.parent.color = NodeColor.RED;
                    recolorCount += 2;
                    emitTrace(Category.RECOLOR,
                            String.format("Inserção Caso 3 espelhado (Tio Preto): pai(%dms)=PRETO, avô(%dms)=VERMELHO.",
                                    z.parent.key, z.parent.parent.key));
                    leftRotate(z.parent.parent);
                }
            }
        }

        if (root.color == NodeColor.RED) {
            root.color = NodeColor.BLACK;
            recolorCount++;
            emitTrace(Category.RECOLOR,
                    String.format("Raiz (vruntime=%dms) recolorida para PRETO (Propriedade 2).", root.key));
        }
    }

    private void leftRotate(RBNode x) {
        RBNode y = x.right;
        if (y == nil) {
            return;
        }

        x.right = y.left;
        if (y.left != nil) {
            y.left.parent = x;
        }
        y.parent = x.parent;
        if (x.parent == nil) {
            root = y;
        } else if (x == x.parent.left) {
            x.parent.left = y;
        } else {
            x.parent.right = y;
        }
        y.left = x;
        x.parent = y;

        rotationCount++;
        emitTrace(Category.ROTATION,
                String.format("Rotação à ESQUERDA em x=%dms (novo topo da subárvore: y=%dms).", x.key, y.key));
    }

    private void rightRotate(RBNode y) {
        RBNode x = y.left;
        if (x == nil) {
            return;
        }

        y.left = x.right;
        if (x.right != nil) {
            x.right.parent = y;
        }
        x.parent = y.parent;
        if (y.parent == nil) {
            root = x;
        } else if (y == y.parent.right) {
            y.parent.right = x;
        } else {
            y.parent.left = x;
        }
        x.right = y;
        y.parent = x;

        rotationCount++;
        emitTrace(Category.ROTATION,
                String.format("Rotação à DIREITA em y=%dms (novo topo da subárvore: x=%dms).", y.key, x.key));
    }

    public boolean searchByVruntimeSilentCheck(long vruntime) {
        RBNode current = root;
        while (current != nil) {
            if (vruntime == current.key) {
                return true;
            }
            current = (vruntime < current.key) ? current.left : current.right;
        }
        return false;
    }

    public SearchResult searchByVruntime(long vruntime) {
        if (vruntime < 0) {
            throw new IllegalArgumentException("vruntime para busca não pode ser negativo.");
        }
        List<RBNode> path = new ArrayList<>();
        RBNode current = root;
        int comparisons = 0;

        while (current != nil) {
            path.add(current);
            comparisons++;
            if (vruntime == current.key) {
                emitTrace(Category.SEARCH,
                        String.format("Busca O(log n) por vruntime=%dms encontrou PID=%d (%s) em %d comparação(ões).",
                                vruntime, current.process.getPid(), current.process.getName(), comparisons));
                return new SearchResult(current.process, current, path, comparisons);
            } else if (vruntime < current.key) {
                current = current.left;
            } else {
                current = current.right;
            }
        }

        emitTrace(Category.SEARCH,
                String.format("Busca O(log n) por vruntime=%dms não encontrou processo (%d comparação(ões)).",
                        vruntime, comparisons));
        return new SearchResult(null, null, path, comparisons);
    }

    public SearchResult searchByPid(int pid) {
        if (pid <= 0) {
            throw new IllegalArgumentException("PID deve ser positivo.");
        }
        RBNode found = findNodeByPid(root, pid);
        if (found == nil) {
            emitTrace(Category.SEARCH, String.format("Busca por PID=%d não encontrou processo na árvore.", pid));
            return new SearchResult(null, null, Collections.emptyList(), 0);
        }

        return searchByVruntime(found.key);
    }

    private RBNode findNodeByPid(RBNode node, int pid) {
        if (node == nil) {
            return nil;
        }
        if (node.process.getPid() == pid) {
            return node;
        }
        RBNode leftFound = findNodeByPid(node.left, pid);
        if (leftFound != nil) {
            return leftFound;
        }
        return findNodeByPid(node.right, pid);
    }

    public ProcessInfo peekMinimum() {
        if (isEmpty()) {
            return null;
        }
        return minimum(root).process;
    }

    public RBNode minimumNode() {
        if (isEmpty()) {
            return nil;
        }
        return minimum(root);
    }

    private RBNode minimum(RBNode node) {
        RBNode current = node;
        while (current.left != nil) {
            current = current.left;
        }
        return current;
    }

    public ProcessInfo deleteByVruntime(long vruntime) {
        if (isEmpty() || vruntime < 0) {
            return null;
        }
        RBNode z = root;
        while (z != nil && z.key != vruntime) {
            z = (vruntime < z.key) ? z.left : z.right;
        }
        if (z == nil) {
            return null;
        }
        return deleteNode(z);
    }

    private ProcessInfo deleteNode(RBNode z) {
        ProcessInfo removedProcess = z.process;
        RBNode y = z;
        NodeColor yOriginalColor = y.color;
        RBNode x;

        if (z.left == nil) {
            x = z.right;
            transplant(z, z.right);
        } else if (z.right == nil) {
            x = z.left;
            transplant(z, z.left);
        } else {
            y = minimum(z.right);
            yOriginalColor = y.color;
            x = y.right;
            if (y.parent == z) {
                x.parent = y;
            } else {
                transplant(y, y.right);
                y.right = z.right;
                y.right.parent = y;
            }
            transplant(z, y);
            y.left = z.left;
            y.left.parent = y;
            y.color = z.color;
        }

        size--;

        if (yOriginalColor == NodeColor.BLACK) {
            doubleBlackCount++;
            emitTrace(Category.DOUBLE_BLACK,
                    String.format("Remoção de vruntime=%dms (PID=%d): nó removido/movido era PRETO -> iniciando ajuste de Duplo-Preto.",
                            removedProcess.getVruntime(), removedProcess.getPid()));
            deleteFixup(x);
        } else {
            emitTrace(Category.INFO,
                    String.format("Remoção de vruntime=%dms (PID=%d): nó era VERMELHO -> sem violação de altura negra.",
                            removedProcess.getVruntime(), removedProcess.getPid()));
        }

        nil.parent = nil;
        nil.color = NodeColor.BLACK;
        return removedProcess;
    }

    private void transplant(RBNode u, RBNode v) {
        if (u.parent == nil) {
            root = v;
        } else if (u == u.parent.left) {
            u.parent.left = v;
        } else {
            u.parent.right = v;
        }
        v.parent = u.parent;
    }

    private void deleteFixup(RBNode x) {
        while (x != root && x.color == NodeColor.BLACK) {
            if (x == x.parent.left) {
                RBNode w = x.parent.right;
                if (w.color == NodeColor.RED) {

                    emitTrace(Category.DOUBLE_BLACK,
                            String.format("Duplo-Preto Caso 1: irmão w(%dms) é VERMELHO -> recoloração + rotação à esquerda no pai(%dms).",
                                    w.key, x.parent.key));
                    w.color = NodeColor.BLACK;
                    x.parent.color = NodeColor.RED;
                    recolorCount += 2;
                    leftRotate(x.parent);
                    w = x.parent.right;
                }
                if (w.left.color == NodeColor.BLACK && w.right.color == NodeColor.BLACK) {

                    emitTrace(Category.DOUBLE_BLACK,
                            String.format("Duplo-Preto Caso 2: irmão w(%s) PRETO com 2 filhos PRETOS -> w=VERMELHO e duplo-preto sobe para pai(%dms).",
                                    w == nil ? "NIL" : w.key + "ms", x.parent.key));
                    if (w != nil) {
                        w.color = NodeColor.RED;
                        recolorCount++;
                    }
                    x = x.parent;
                } else {
                    if (w.right.color == NodeColor.BLACK) {

                        emitTrace(Category.DOUBLE_BLACK,
                                String.format("Duplo-Preto Caso 3: irmão w(%dms) PRETO com sobrinho próximo VERMELHO -> recoloração + rotação à direita em w.",
                                        w.key));
                        w.left.color = NodeColor.BLACK;
                        w.color = NodeColor.RED;
                        recolorCount += 2;
                        rightRotate(w);
                        w = x.parent.right;
                    }

                    emitTrace(Category.DOUBLE_BLACK,
                            String.format("Duplo-Preto Caso 4: irmão w(%dms) PRETO com sobrinho distante VERMELHO -> ajuste final + rotação à esquerda no pai(%dms).",
                                    w.key, x.parent.key));
                    w.color = x.parent.color;
                    x.parent.color = NodeColor.BLACK;
                    w.right.color = NodeColor.BLACK;
                    recolorCount += 3;
                    leftRotate(x.parent);
                    x = root;
                }
            } else {

                RBNode w = x.parent.left;
                if (w.color == NodeColor.RED) {
                    emitTrace(Category.DOUBLE_BLACK,
                            String.format("Duplo-Preto Caso 1 espelhado: irmão w(%dms) é VERMELHO -> recoloração + rotação à direita no pai(%dms).",
                                    w.key, x.parent.key));
                    w.color = NodeColor.BLACK;
                    x.parent.color = NodeColor.RED;
                    recolorCount += 2;
                    rightRotate(x.parent);
                    w = x.parent.left;
                }
                if (w.right.color == NodeColor.BLACK && w.left.color == NodeColor.BLACK) {
                    emitTrace(Category.DOUBLE_BLACK,
                            String.format("Duplo-Preto Caso 2 espelhado: irmão w(%s) PRETO com 2 filhos PRETOS -> w=VERMELHO e duplo-preto sobe para pai(%dms).",
                                    w == nil ? "NIL" : w.key + "ms", x.parent.key));
                    if (w != nil) {
                        w.color = NodeColor.RED;
                        recolorCount++;
                    }
                    x = x.parent;
                } else {
                    if (w.left.color == NodeColor.BLACK) {
                        emitTrace(Category.DOUBLE_BLACK,
                                String.format("Duplo-Preto Caso 3 espelhado: irmão w(%dms) PRETO com sobrinho próximo VERMELHO -> recoloração + rotação à esquerda em w.",
                                        w.key));
                        w.right.color = NodeColor.BLACK;
                        w.color = NodeColor.RED;
                        recolorCount += 2;
                        leftRotate(w);
                        w = x.parent.left;
                    }
                    emitTrace(Category.DOUBLE_BLACK,
                            String.format("Duplo-Preto Caso 4 espelhado: irmão w(%dms) PRETO com sobrinho distante VERMELHO -> ajuste final + rotação à direita no pai(%dms).",
                                    w.key, x.parent.key));
                    w.color = x.parent.color;
                    x.parent.color = NodeColor.BLACK;
                    w.left.color = NodeColor.BLACK;
                    recolorCount += 3;
                    rightRotate(x.parent);
                    x = root;
                }
            }
        }

        if (x != nil && x.color == NodeColor.RED) {
            x.color = NodeColor.BLACK;
            recolorCount++;
            emitTrace(Category.DOUBLE_BLACK,
                    String.format("Duplo-Preto absorvido no nó vruntime=%dms (recolorido para PRETO).", x.key));
        } else {
            x.color = NodeColor.BLACK;
        }
    }

    public List<ProcessInfo> inOrder() {
        List<ProcessInfo> list = new ArrayList<>(size);
        inOrderTraversal(root, list);
        return list;
    }

    private void inOrderTraversal(RBNode node, List<ProcessInfo> list) {
        if (node == nil) {
            return;
        }
        inOrderTraversal(node.left, list);
        list.add(node.process);
        inOrderTraversal(node.right, list);
    }

    public int getHeight() {
        return computeHeight(root);
    }

    private int computeHeight(RBNode node) {
        if (node == nil) {
            return 0;
        }
        return 1 + Math.max(computeHeight(node.left), computeHeight(node.right));
    }

    public ValidationResult validateProperties() {
        if (nil.color != NodeColor.BLACK) {
            return new ValidationResult(false, 0, size, getHeight(),
                    "Violação da Propriedade 3: sentinela NIL não é PRETO.");
        }
        if (root != nil && root.color != NodeColor.BLACK) {
            return new ValidationResult(false, 0, size, getHeight(),
                    "Violação da Propriedade 2: a raiz não é PRETA.");
        }
        if (root != nil && root.parent != nil) {
            return new ValidationResult(false, 0, size, getHeight(),
                    "Inconsistência estrutural: parent da raiz não aponta para NIL.");
        }

        int[] countedNodes = new int[1];
        try {
            int bh = validateSubtree(root, Long.MIN_VALUE, Long.MAX_VALUE, countedNodes);
            if (countedNodes[0] != size) {
                return new ValidationResult(false, bh, countedNodes[0], getHeight(),
                        "Contagem inconsistente de nós: esperado=" + size + ", real=" + countedNodes[0]);
            }
            return new ValidationResult(true, bh, countedNodes[0], getHeight(),
                    "Todas as 5 propriedades Rubro-Negras preservadas.");
        } catch (IllegalStateException ex) {
            return new ValidationResult(false, -1, countedNodes[0], getHeight(), ex.getMessage());
        }
    }

    private int validateSubtree(RBNode node, long minKey, long maxKey, int[] countedNodes) {
        if (node == nil) {
            return 1;
        }

        countedNodes[0]++;

        if (node.color != NodeColor.RED && node.color != NodeColor.BLACK) {
            throw new IllegalStateException("Violação da Propriedade 1: nó sem cor válida.");
        }
        if (node.key <= minKey || node.key >= maxKey) {
            throw new IllegalStateException(
                    "Violação de BST no nó vruntime=" + node.key + "ms (fora do intervalo esperado).");
        }
        if (node.left != nil && node.left.parent != node) {
            throw new IllegalStateException("Ponteiro parent inconsistente no filho esquerdo de " + node.key);
        }
        if (node.right != nil && node.right.parent != node) {
            throw new IllegalStateException("Ponteiro parent inconsistente no filho direito de " + node.key);
        }

        if (node.color == NodeColor.RED) {
            if (node.left.color == NodeColor.RED || node.right.color == NodeColor.RED) {
                throw new IllegalStateException(
                        "Violação da Propriedade 4: dois nós VERMELHOS consecutivos em vruntime=" + node.key + "ms.");
            }
        }

        int leftBH = validateSubtree(node.left, minKey, node.key, countedNodes);
        int rightBH = validateSubtree(node.right, node.key, maxKey, countedNodes);

        if (leftBH != rightBH) {
            throw new IllegalStateException(
                    "Violação da Propriedade 5: alturas negras divergentes no nó vruntime="
                            + node.key + "ms (esq=" + leftBH + ", dir=" + rightBH + ").");
        }

        return leftBH + (node.color == NodeColor.BLACK ? 1 : 0);
    }
}
