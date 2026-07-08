# Parallelized Abelian Sandpile Simulation
<img width="519" height="519" alt="517" src="https://github.com/user-attachments/assets/eccd3c37-aa11-419e-966b-cf28b0241e2f" />


## Project Overview
This repository contains a high-performance Java implementation of a 2D cellular automaton known as the **Abelian Sandpile**. When an individual coordinate grid cell accumulates 4 or more grains of sand, it collapses ("topples"), distributing one grain to each of its four cardinal neighbors. 

Because grid cells can trigger cascading chain-reaction topples across discrete steps, sequential execution becomes a major computational bottleneck for high-resolution spaces. This project safely parallelizes the simulation space using a shared-memory concurrency model to achieve hardware acceleration.

---

## Concurrent Architecture & Custom Optimizations
Rather than relying on basic parallel loops, this implementation introduces structural optimizations to maximize thread efficiency and limit memory pressure:

1. **Adaptable Row-Splitting Cutoff:** The 2D matrix is recursively split in half by rows using a divide-and-conquer Fork/Join topology. To maintain balance across varying CPU architectures, the execution threshold is set dynamically based on the hardware profile:
   $$\text{Threshold} = \frac{\text{Total Rows}}{\text{Available Processors} - 1}$$
2. **Double-Buffered Pointer Swapping:** To eliminate the overhead of writing changes cell-by-cell between simulation steps, the pipeline utilizes a single extra array and swaps memory references dynamically at the end of each step.
3. **Lightweight Task Payload:** Implemented an optimized inner class `updateTask` to isolate the core compute functions. This avoids memory bloating by decoupling thread generation from the heavier global simulation control structures.

---

## Experimental Performance Benchmarking

A core component of this project involved an empirical complexity analysis to evaluate real-world speedup ($S = \frac{T_{sequential}}{T_{parallel}}$) against ideal linear scaling projections:

* **The Problem-Size Threshold:** Testing verified that parallelization overhead makes small grid spaces (below $500 \times 500$) slower than serial execution due to thread synchronization limits. However, on massive problem sizes, parallel processing heavily outperforms sequential execution as compute density scales.
* **Symmetric vs. Chaotic Workloads:** Evaluated performance differences between uniform grid layouts (initialized with 4 grains per cell) and concentrated point loads (e.g., center cell initialized with 4,096+ grains), mapping out how localized wave-front decays impact thread workload balance.

---

## Simulation Output Gallery

The simulation successfully models complex emergent fractals and stable structures from chaotic point distributions:

| Center Initialization 4096 grains | <br>
<img width="245" height="245" alt="243x243centre4096" src="https://github.com/user-attachments/assets/3f370b50-4f9c-4914-95f6-855efb2bd72c" />
<br>

| Uniform Initialization 4 grains | <br>
<img width="258" height="258" alt="256x256all4" src="https://github.com/user-attachments/assets/8ed5a97e-0ac5-46d1-bd25-390188261663" />
<br>

---

## Academic Context
This repository represents individual coursework completed during the **CSC2002S (Parallel & Concurrent Programming)** curriculum at the University of Cape Town. It validates practical experience in multi-core resource optimization, thread synchronization safety, and empirical performance profiling.
