package br.unirv.ed2.cfs;

import br.unirv.ed2.cfs.model.ProcessInfo;
import br.unirv.ed2.cfs.scheduler.CFSScheduler;
import br.unirv.ed2.cfs.structure.RedBlackTree;
import br.unirv.ed2.cfs.structure.RedBlackTree.SearchResult;
import br.unirv.ed2.cfs.structure.RedBlackTree.ValidationResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class RedBlackTreeTest {

    private static int passed = 0;

    public static void main(String[] args) {
        testSequentialAscendingInsertions();
        testSequentialDescendingInsertions();
        testRandomInsertAndDeleteStress();
        testSearchAndInOrder();
        testDefensiveValidations();
        testCfsSchedulerFullLifecycle();

        System.out.println("===================================================");
        System.out.println("TODOS OS TESTES PASSARAM COM SUCESSO! (" + passed + " suítes)");
        System.out.println("===================================================");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FALHA: " + message);
        }
    }

    private static void assertValidTree(RedBlackTree tree, String context) {
        ValidationResult res = tree.validateProperties();
        assertTrue(res.isValid(), context + " -> " + res.getDetails());
    }

    private static void testSequentialAscendingInsertions() {
        RedBlackTree tree = new RedBlackTree();
        for (int i = 1; i <= 100; i++) {
            tree.insert(new ProcessInfo(i, "p-" + i, 0, i * 10L, 100));
            assertValidTree(tree, "Inserção crescente i=" + i);
        }
        assertTrue(tree.size() == 100, "Tamanho esperado = 100");

        assertTrue(tree.getHeight() <= 14, "Altura deve respeitar limite O(log n), atual=" + tree.getHeight());
        assertTrue(tree.getRotationCount() > 0, "Rotações devem ter ocorrido");
        passed++;
        System.out.println("[OK] testSequentialAscendingInsertions (altura=" + tree.getHeight() + ")");
    }

    private static void testSequentialDescendingInsertions() {
        RedBlackTree tree = new RedBlackTree();
        for (int i = 100; i >= 1; i--) {
            tree.insert(new ProcessInfo(i, "p-" + i, 0, i * 10L, 100));
            assertValidTree(tree, "Inserção decrescente i=" + i);
        }
        assertTrue(tree.size() == 100, "Tamanho esperado = 100");
        assertTrue(tree.getHeight() <= 14, "Altura deve respeitar limite O(log n), atual=" + tree.getHeight());
        passed++;
        System.out.println("[OK] testSequentialDescendingInsertions (altura=" + tree.getHeight() + ")");
    }

    private static void testRandomInsertAndDeleteStress() {
        RedBlackTree tree = new RedBlackTree();
        Random rng = new Random(42L);
        List<Long> keys = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            keys.add(i * 5L);
        }
        Collections.shuffle(keys, rng);

        for (int i = 0; i < keys.size(); i++) {
            long k = keys.get(i);
            tree.insert(new ProcessInfo(i + 1, "proc-" + k, (i % 11) - 5, k, 120));
            assertValidTree(tree, "Stress insert k=" + k);
        }

        Collections.shuffle(keys, rng);
        for (Long k : keys) {
            ProcessInfo removed = tree.deleteByVruntime(k);
            assertTrue(removed != null && removed.getVruntime() == k, "Deveria remover chave " + k);
            assertValidTree(tree, "Stress delete k=" + k);
        }

        assertTrue(tree.isEmpty(), "Árvore deve estar vazia após remover todos os elementos");
        assertTrue(tree.getDoubleBlackCount() > 0, "Ajuste de duplo-preto deve ter sido acionado");
        passed++;
        System.out.println("[OK] testRandomInsertAndDeleteStress (duplo-preto acionado "
                + tree.getDoubleBlackCount() + "x)");
    }

    private static void testSearchAndInOrder() {
        RedBlackTree tree = new RedBlackTree();
        long[] values = {50, 20, 80, 10, 30, 70, 90, 25};
        for (int i = 0; i < values.length; i++) {
            tree.insert(new ProcessInfo(500 + i, "task-" + values[i], 0, values[i], 100));
        }

        SearchResult found = tree.searchByVruntime(25);
        assertTrue(found.isFound(), "Deveria encontrar vruntime=25");
        assertTrue(found.getComparisons() <= 4, "Busca O(log n) deveria fazer <= 4 comparações");

        SearchResult notFound = tree.searchByVruntime(999);
        assertTrue(!notFound.isFound(), "Não deveria encontrar vruntime=999");

        List<ProcessInfo> ordered = tree.inOrder();
        assertTrue(ordered.size() == values.length, "Percurso em-ordem deve conter todos os processos");
        for (int i = 1; i < ordered.size(); i++) {
            assertTrue(ordered.get(i - 1).getVruntime() < ordered.get(i).getVruntime(),
                    "Percurso em-ordem deve estar estritamente ordenado");
        }
        assertTrue(tree.peekMinimum().getVruntime() == 10L, "Menor vruntime deve ser 10ms");
        passed++;
        System.out.println("[OK] testSearchAndInOrder");
    }

    private static void testDefensiveValidations() {
        RedBlackTree tree = new RedBlackTree();

        assertTrue(tree.deleteByVruntime(10) == null, "Remoção em árvore vazia deve retornar null sem crash");
        assertTrue(tree.peekMinimum() == null, "Mínimo em árvore vazia deve retornar null");
        assertTrue(!tree.searchByVruntime(10).isFound(), "Busca em árvore vazia não deve lançar exceção");

        tree.insert(new ProcessInfo(1, "init", 0, 100, 50));

        boolean dupKeyRejected = false;
        try {
            tree.insert(new ProcessInfo(2, "dup-key", 0, 100, 50));
        } catch (IllegalArgumentException ex) {
            dupKeyRejected = true;
        }
        assertTrue(dupKeyRejected, "Chave vruntime duplicada deve ser rejeitada");

        boolean dupPidRejected = false;
        try {
            tree.insert(new ProcessInfo(1, "dup-pid", 0, 200, 50));
        } catch (IllegalArgumentException ex) {
            dupPidRejected = true;
        }
        assertTrue(dupPidRejected, "PID duplicado deve ser rejeitado");

        boolean negativeRejected = false;
        try {
            new ProcessInfo(3, "neg", 0, -5, 50);
        } catch (IllegalArgumentException ex) {
            negativeRejected = true;
        }
        assertTrue(negativeRejected, "vruntime negativo deve ser rejeitado");

        passed++;
        System.out.println("[OK] testDefensiveValidations");
    }

    private static void testCfsSchedulerFullLifecycle() {
        CFSScheduler scheduler = new CFSScheduler();
        scheduler.loadLinuxCfsScenario();
        assertValidTree(scheduler.getTree(), "Cenário inicial CFS");

        int safetyCounter = 0;
        while (!scheduler.getTree().isEmpty() && safetyCounter < 500) {
            scheduler.executeNextQuantum(25);
            assertValidTree(scheduler.getTree(), "Após quantum #" + safetyCounter);
            safetyCounter++;
        }

        assertTrue(scheduler.getTree().isEmpty(), "Todos os processos devem concluir dentro do limite");
        assertTrue(scheduler.getFinishedProcesses().size() == 8, "Os 8 processos devem estar finalizados");
        passed++;
        System.out.println("[OK] testCfsSchedulerFullLifecycle (" + safetyCounter + " quantums)");
    }
}
