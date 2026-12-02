package br.unirv.ed2.cfs.model;

public class ProcessInfo {

    public enum State {
        READY("Pronto (Na Árvore)"),
        RUNNING("Em Execução"),
        FINISHED("Finalizado");

        private final String label;

        State(String label) {
            this.label = label;
        }

        public String getLabel() {
            return label;
        }
    }

    private final int pid;
    private final String name;
    private final int nice;
    private final int weight;
    private long vruntime;
    private final long burstTime;
    private long executedTime;
    private State state;

    public ProcessInfo(int pid, String name, int nice, long vruntime, long burstTime) {
        if (pid <= 0) {
            throw new IllegalArgumentException("PID deve ser um número inteiro positivo.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Nome do processo não pode ser vazio.");
        }
        if (nice < -20 || nice > 19) {
            throw new IllegalArgumentException("Valor nice deve estar entre -20 e +19.");
        }
        if (vruntime < 0) {
            throw new IllegalArgumentException("vruntime não pode ser negativo.");
        }
        if (burstTime <= 0) {
            throw new IllegalArgumentException("Tempo de burst deve ser maior que zero.");
        }

        this.pid = pid;
        this.name = name.trim();
        this.nice = nice;
        this.weight = computeWeight(nice);
        this.vruntime = vruntime;
        this.burstTime = burstTime;
        this.executedTime = 0;
        this.state = State.READY;
    }

    public static int computeWeight(int nice) {
        double raw = 1024.0 / Math.pow(1.25, nice);
        return Math.max(15, (int) Math.round(raw));
    }

    public long computeVruntimeDelta(long realCpuDeltaMs) {
        long delta = Math.round(realCpuDeltaMs * (1024.0 / weight));
        return Math.max(1L, delta);
    }

    public int getPid() {
        return pid;
    }

    public String getName() {
        return name;
    }

    public int getNice() {
        return nice;
    }

    public int getWeight() {
        return weight;
    }

    public long getVruntime() {
        return vruntime;
    }

    public void setVruntime(long vruntime) {
        if (vruntime < 0) {
            throw new IllegalArgumentException("vruntime não pode ser negativo.");
        }
        this.vruntime = vruntime;
    }

    public long getBurstTime() {
        return burstTime;
    }

    public long getExecutedTime() {
        return executedTime;
    }

    public void addExecutedTime(long deltaMs) {
        if (deltaMs > 0) {
            this.executedTime = Math.min(burstTime, this.executedTime + deltaMs);
        }
    }

    public long getRemainingTime() {
        return Math.max(0L, burstTime - executedTime);
    }

    public boolean isCompleted() {
        return executedTime >= burstTime;
    }

    public State getState() {
        return state;
    }

    public void setState(State state) {
        this.state = state;
    }

    @Override
    public String toString() {
        return String.format("PID=%d (%s) | vruntime=%dms | nice=%d | restante=%dms",
                pid, name, vruntime, nice, getRemainingTime());
    }
}
