package br.unirv.ed2.cfs.scheduler;

import br.unirv.ed2.cfs.model.OperationTrace;
import br.unirv.ed2.cfs.model.OperationTrace.Category;
import br.unirv.ed2.cfs.model.ProcessInfo;
import br.unirv.ed2.cfs.model.ProcessInfo.State;
import br.unirv.ed2.cfs.structure.RedBlackTree;
import br.unirv.ed2.cfs.structure.RedBlackTree.SearchResult;
import br.unirv.ed2.cfs.structure.RedBlackTree.ValidationResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CFSScheduler {

    public static class ExecutionOutcome {
        private final ProcessInfo process;
        private final long executedMs;
        private final boolean finished;
        private final long previousVruntime;
        private final long newVruntime;
        private final String summary;

        public ExecutionOutcome(ProcessInfo process, long executedMs, boolean finished,
                                long previousVruntime, long newVruntime, String summary) {
            this.process = process;
            this.executedMs = executedMs;
            this.finished = finished;
            this.previousVruntime = previousVruntime;
            this.newVruntime = newVruntime;
            this.summary = summary;
        }

        public ProcessInfo getProcess() {
            return process;
        }

        public long getExecutedMs() {
            return executedMs;
        }

        public boolean isFinished() {
            return finished;
        }

        public long getPreviousVruntime() {
            return previousVruntime;
        }

        public long getNewVruntime() {
            return newVruntime;
        }

        public String getSummary() {
            return summary;
        }
    }

    private final RedBlackTree tree;
    private final List<OperationTrace> logs;
    private final List<ProcessInfo> finishedProcesses;
    private SearchResult lastSearchResult;
    private long totalCpuTimeMs;
    private int nextSuggestedPid = 1001;

    public CFSScheduler() {
        this.tree = new RedBlackTree();
        this.logs = new ArrayList<>();
        this.finishedProcesses = new ArrayList<>();
        this.tree.setTraceListener(logs::add);
        addLog(Category.INFO, "Escalonador Linux CFS inicializado com Árvore Rubro-Negra vazia.");
    }

    public RedBlackTree getTree() {
        return tree;
    }

    public List<OperationTrace> getLogs() {
        return Collections.unmodifiableList(logs);
    }

    public List<ProcessInfo> getFinishedProcesses() {
        return Collections.unmodifiableList(finishedProcesses);
    }

    public SearchResult getLastSearchResult() {
        return lastSearchResult;
    }

    public void clearLastSearchResult() {
        this.lastSearchResult = null;
    }

    public long getTotalCpuTimeMs() {
        return totalCpuTimeMs;
    }

    public int getNextSuggestedPid() {
        return nextSuggestedPid;
    }

    private void addLog(Category category, String message) {
        logs.add(new OperationTrace(category, message));
    }

    public ProcessInfo createProcess(int pid, String name, int nice, long vruntime, long burstTime) {
        if (isPidInFinishedHistory(pid)) {
            throw new IllegalArgumentException(
                    "PID=" + pid + " já foi utilizado por um processo finalizado nesta sessão.");
        }
        ProcessInfo process = new ProcessInfo(pid, name, nice, vruntime, burstTime);
        tree.insert(process);
        if (pid >= nextSuggestedPid) {
            nextSuggestedPid = pid + 1;
        }
        lastSearchResult = null;
        return process;
    }

    private boolean isPidInFinishedHistory(int pid) {
        for (ProcessInfo p : finishedProcesses) {
            if (p.getPid() == pid) {
                return true;
            }
        }
        return false;
    }

    public SearchResult searchByVruntime(long vruntime) {
        SearchResult result = tree.searchByVruntime(vruntime);
        this.lastSearchResult = result;
        return result;
    }

    public SearchResult searchByPid(int pid) {
        SearchResult result = tree.searchByPid(pid);
        this.lastSearchResult = result;
        return result;
    }

    public ExecutionOutcome executeNextQuantum(long quantumMs) {
        if (quantumMs <= 0) {
            throw new IllegalArgumentException("O quantum de execução deve ser maior que zero.");
        }
        if (tree.isEmpty()) {
            throw new IllegalStateException("Não há processos na fila de prontos para executar.");
        }

        ProcessInfo next = tree.peekMinimum();
        long prevVruntime = next.getVruntime();
        long actualRun = Math.min(quantumMs, next.getRemainingTime());

        addLog(Category.SCHEDULER,
                String.format("CFS selecionou menor vruntime=%dms -> PID=%d (%s, nice=%d, peso=%d).",
                        prevVruntime, next.getPid(), next.getName(), next.getNice(), next.getWeight()));

        tree.deleteByVruntime(prevVruntime);
        next.addExecutedTime(actualRun);
        totalCpuTimeMs += actualRun;
        lastSearchResult = null;

        if (next.isCompleted()) {
            next.setState(State.FINISHED);
            finishedProcesses.add(next);
            String summary = String.format(
                    "PID=%d (%s) executou %dms, completou o burst (%dms) e foi FINALIZADO.",
                    next.getPid(), next.getName(), actualRun, next.getBurstTime());
            addLog(Category.SCHEDULER, summary);
            return new ExecutionOutcome(next, actualRun, true, prevVruntime, prevVruntime, summary);
        }

        long vruntimeDelta = next.computeVruntimeDelta(actualRun);
        long candidateVruntime = prevVruntime + vruntimeDelta;
        while (tree.searchByVruntimeSilentCheck(candidateVruntime)) {
            candidateVruntime++;
        }

        if (candidateVruntime != prevVruntime + vruntimeDelta) {
            addLog(Category.SCHEDULER,
                    String.format("Ajuste de desempate em vruntime: %dms -> %dms (chave única na árvore).",
                            prevVruntime + vruntimeDelta, candidateVruntime));
        }

        next.setVruntime(candidateVruntime);
        next.setState(State.READY);
        tree.insert(next);

        String summary = String.format(
                "PID=%d (%s) executou %dms reais -> vruntime %dms -> %dms (restam %dms).",
                next.getPid(), next.getName(), actualRun, prevVruntime, candidateVruntime, next.getRemainingTime());
        addLog(Category.SCHEDULER, summary);
        return new ExecutionOutcome(next, actualRun, false, prevVruntime, candidateVruntime, summary);
    }

    public ProcessInfo terminateNextProcess() {
        if (tree.isEmpty()) {
            throw new IllegalStateException("Árvore vazia: não há processo para finalizar.");
        }
        ProcessInfo min = tree.peekMinimum();
        return terminateByVruntime(min.getVruntime());
    }

    public ProcessInfo terminateByVruntime(long vruntime) {
        if (tree.isEmpty()) {
            throw new IllegalStateException("Árvore vazia: não há processo para remover.");
        }
        if (vruntime < 0) {
            throw new IllegalArgumentException("vruntime não pode ser negativo.");
        }

        ProcessInfo removed = tree.deleteByVruntime(vruntime);
        if (removed == null) {
            throw new IllegalArgumentException("Nenhum processo encontrado com vruntime=" + vruntime + "ms.");
        }

        long remaining = removed.getRemainingTime();
        if (remaining > 0) {
            removed.addExecutedTime(remaining);
            totalCpuTimeMs += remaining;
        }
        removed.setState(State.FINISHED);
        finishedProcesses.add(removed);
        lastSearchResult = null;
        addLog(Category.SCHEDULER,
                String.format("Processo FINALIZADO e removido da árvore: PID=%d (%s), vruntime=%dms.",
                        removed.getPid(), removed.getName(), vruntime));
        return removed;
    }

    public ProcessInfo terminateByPid(int pid) {
        if (tree.isEmpty()) {
            throw new IllegalStateException("Árvore vazia: não há processo para remover.");
        }
        SearchResult found = tree.searchByPid(pid);
        if (!found.isFound()) {
            throw new IllegalArgumentException("Nenhum processo encontrado na árvore com PID=" + pid + ".");
        }
        return terminateByVruntime(found.getProcess().getVruntime());
    }

    public List<ProcessInfo> getReadyQueueInOrder() {
        return tree.inOrder();
    }

    public ValidationResult validateTree() {
        return tree.validateProperties();
    }

    public void reset() {
        tree.clear();
        logs.clear();
        finishedProcesses.clear();
        lastSearchResult = null;
        totalCpuTimeMs = 0;
        nextSuggestedPid = 1001;
        addLog(Category.INFO, "Simulador reiniciado. Árvore Rubro-Negra limpa.");
    }

    public void loadLinuxCfsScenario() {
        reset();
        addLog(Category.INFO, "Carregando cenário: Processos Linux CFS típicos...");
        createProcess(101, "systemd", -5, 40, 120);
        createProcess(102, "postgres", -2, 85, 200);
        createProcess(103, "nginx-worker", 0, 20, 90);
        createProcess(104, "sshd", 0, 60, 60);
        createProcess(105, "javac-build", 5, 110, 180);
        createProcess(106, "chrome-tab", 0, 35, 150);
        createProcess(107, "backup-cron", 10, 150, 240);
        createProcess(108, "pulseaudio", -10, 15, 100);
        nextSuggestedPid = 109;
    }

    public void loadSequentialScenario() {
        reset();
        addLog(Category.INFO, "Carregando cenário: Inserção Sequencial Crescente (vruntime 10..80)...");
        long[] vruntimes = {10, 20, 30, 40, 50, 60, 70, 80};
        String[] names = {"proc-A", "proc-B", "proc-C", "proc-D", "proc-E", "proc-F", "proc-G", "proc-H"};
        for (int i = 0; i < vruntimes.length; i++) {
            createProcess(201 + i, names[i], 0, vruntimes[i], 100);
        }
        nextSuggestedPid = 209;
    }

    public void loadDoubleBlackScenario() {
        reset();
        addLog(Category.INFO, "Carregando cenário: Demonstração de Duplo-Preto (remova vruntime 10, 25 ou 40)...");
        long[] keys = {30, 15, 50, 10, 25, 40, 60, 5, 55, 70};
        for (int i = 0; i < keys.length; i++) {
            createProcess(301 + i, "task-" + keys[i], 0, keys[i], 80);
        }
        nextSuggestedPid = 311;
    }

    public void logError(String message) {
        addLog(Category.ERROR, message);
    }
}
