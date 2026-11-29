# Day 48: Fourier Heat Conduction in Solids

> **Week 7: Thermodynamics • Kinetic Heat Theory, Entropy & Carnot Cycles**  
> *Topic Subtitle: Thermal Conductivity, Diffusivity & Temperature Gradients*

---

## 1. Physical Phenomenon & Intuitive Background

**Visual Hook:** Apply the flame of a blowtorch to one end of a composite metallic rod made of copper, steel, and ceramic glass. Within seconds, the copper end glows hot and burns your fingers at the far end, while the ceramic glass section remains completely cool to the touch.

### Scientific Principles & Mechanism
Heat energy spontaneously flows from regions of higher temperature to regions of lower temperature via thermal conduction:
1. **Fourier's Law (1822):** Formulated by Joseph Fourier in *Théorie analytique de la chaleur*, the local conductive heat flux vector $\mathbf{q}$ is directly proportional to the negative spatial temperature gradient:
   $$\mathbf{q} = -k \nabla T$$
   The negative sign guarantees that heat flows down the temperature slope from hot to cold, adhering to the Second Law of Thermodynamics.
2. **Microscopic Transport Mechanisms:**
   - **Metals (Conductors):** Heat is carried predominantly by the delocalized conduction electron gas ($k_e \approx 90\%\text{--}99\%$ of total conduction), obeying the Wiedemann-Franz law ($k / \sigma = L T$). Copper exhibits immense thermal conductivity ($k \approx 401\ \text{W/(m}\cdot\text{K)}$).
   - **Non-Metals & Insulators:** Without free valence electrons, heat must be transported solely via quantized crystal lattice vibrations (phonons). Umklapp phonon scattering severely impedes thermal transport in glass and wood ($k \approx 0.15\text{--}1.2\ \text{W/(m}\cdot\text{K)}$).
3. **Transient vs. Steady-State Diffusion:**
   - **Transient Phase:** A propagating thermal wave travels through the solid governed by thermal diffusivity $\alpha = \frac{k}{\rho c_p}$.
   - **Steady-State Phase:** As time $t \to \infty$, the temperature profile straightens into a linear slope ($d^2T/dx^2 = 0$) where heat in equals heat out. In composite rods, the slope changes sharply at material interfaces: steeper gradients occur across poor conductors ($|dT/dx| \propto 1/k$).

### Laboratory / Kitchen Protocol (Try It At Home)
> Place an ice cube on an aluminum baking sheet and an identical ice cube on a plastic or wooden cutting board at the same room temperature:
> - The ice on aluminum melts rapidly in under 2 minutes, feeling freezing cold under your finger.
> - The ice on wood melts slowly over 15 minutes.
> - Even though both surfaces are at the exact same temperature ($20^\circ\text{C}$), aluminum conducts thermal energy into the ice over $40\times$ faster!

---

## 2. Mathematical Foundation & Governing Equations

### 2.1 The 3 Theoretical Pillars

#### Pillar 1: Fourier's Law of Thermal Conduction
For one-dimensional heat transport along coordinate $x$:

$$q_x = -k \frac{\partial T}{\partial x}$$

Where:
- $q_x$: Heat flux density ($\text{W/m}^2$)
- $k$: Thermal conductivity ($\text{W/(m}\cdot\text{K)}$)
- $\frac{\partial T}{\partial x}$: Temperature gradient ($\text{K/m}$)

The total thermal heat power $P$ conducted through a cross-sectional area $A$ is:

$$P = q_x A = -k A \frac{\partial T}{\partial x}$$

#### Pillar 2: 1D Transient Heat Diffusion Equation
Applying the conservation of energy to an infinitesimal control volume $\Delta x$:

$$\rho c_p A \frac{\partial T}{\partial t} \Delta x = \left[ q_x(x) - q_x(x + \Delta x) \right] A - h P_{\text{perimeter}} (T - T_{\text{ambient}}) \Delta x$$

Dividing by $\Delta x$ and taking the limit $\Delta x \to 0$ yields the parabolic partial differential equation:

$$\frac{\partial T}{\partial t} = \alpha \frac{\partial^2 T}{\partial x^2} - \frac{h P}{\rho c_p A} (T - T_{\text{ambient}})$$

Where thermal diffusivity $\alpha$ is defined as:

$$\alpha = \frac{k}{\rho c_p}\quad (\text{m}^2/\text{s})$$

Thermal diffusivity measures the rate at which heat diffuses through a material relative to its volumetric heat capacity ($\rho c_p$).

#### Pillar 3: Interface Continuity in Composite Media
For two materials $A$ and $B$ bonded in series at interface $x_0$, steady-state energy conservation mandates continuity of both temperature and heat flux:

$$T_A(x_0) = T_B(x_0)$$
$$-k_A \left.\frac{\partial T_A}{\partial x}\right|_{x_0} = -k_B \left.\frac{\partial T_B}{\partial x}\right|_{x_0}$$

This directly leads to the thermal slope ratio:

$$\frac{(\partial T_A / \partial x)}{(\partial T_B / \partial x)} = \frac{k_B}{k_A}$$

Poor conductors (low $k$) require a much steeper thermal gradient to transmit the same heat flux.

---

## 3. Physical Parameters & SI Units Table

| Parameter Symbol | Description | Copper Value | Carbon Steel Value | Ceramic Glass Value | SI Unit |
| :--- | :--- | :--- | :--- | :--- | :--- |
| $k$ | Thermal Conductivity | $401.0$ | $50.0$ | $1.2$ | $\text{W/(m}\cdot\text{K)}$ |
| $\rho$ | Mass Density | $8960$ | $7850$ | $2500$ | $\text{kg/m}^3$ |
| $c_p$ | Specific Heat Capacity | $385$ | $490$ | $840$ | $\text{J/(kg}\cdot\text{K)}$ |
| $\alpha = k / (\rho c_p)$ | Thermal Diffusivity | $111 \times 10^{-6}$ | $13 \times 10^{-6}$ | $0.57 \times 10^{-6}$ | $\text{m}^2/\text{s}$ |
| $q$ | Conductive Heat Flux | Dynamic | Dynamic | Dynamic | $\text{W/m}^2$ |
| $h$ | Air Convective Coefficient | $10\text{--}25$ | $10\text{--}25$ | $10\text{--}25$ | $\text{W/(m}^2\cdot\text{K)}$ |
| $\tau = L^2 / \alpha$ | Characteristic Diffusion Time | $\approx 0.8$ | $\approx 6.9$ | $\approx 158$ | $\text{seconds}$ |

---

## 4. Simulation Architecture & Code Breakdown

### Source Location
- **Primary Composable:** [`FourierHeatExperiment`](./FourierHeatExperiment.kt)
- **Package:** `com.geosid.simplephysics.ui.experiments.week7.Day48`
- **Framework:** Compose Multiplatform with Canvas rendering and 1D finite-difference FTCS heat solver.

### Key Simulation Engines
1. **Finite-Difference Diffusion Solver (`withFrameNanos`):**
   - Discretizes the 30 cm rod into 60 spatial nodes ($\Delta x = 5\ \text{mm}$).
   - Employs 25 sub-steps per frame to satisfy the numerical stability criterion ($\alpha \frac{\Delta t}{\Delta x^2} \le 0.45$).
   - Dynamically accounts for spatial variations in thermal conductivity $k(x)$ and convective cooling to air.
2. **Real-Time Temperature Curve $T(x)$:**
   - Plots the continuous temperature distribution profile in an inset HUD chart above the rod.
   - Highlights the gradual transition from initial transient curve into a steady-state line.
3. **Heat Flux Vector Field ($q = -k \nabla T$):**
   - Computes local spatial derivatives $\frac{\partial T}{\partial x}$ and renders animated arrows along the rod showing thermal power flow.
4. **Interactive Heat Source & Materials:**
   - Moveable blowtorch flame via direct touch/drag anywhere along the rod.
   - Instant switching between Copper, Aluminum, Carbon Steel, Ceramic Glass, and Composite layered bars.
   - "Thermal Shock" button that injects a high-energy pulse into the rod.

---

## 5. Suggested Investigations & Experiments
1. **The Material Race:** Set $T_{\text{hot}} = 400^\circ\text{C}$ on Copper and measure how many seconds it takes for the midpoint to reach $100^\circ\text{C}$. Then switch to Steel and observe the $8\times$ slowdown!
2. **The Composite Slope Break:** Switch to the "Composite Bar" preset. Watch how the temperature curve forms sharp slope breaks at the Copper-Steel and Steel-Glass junctions.
3. **Convective Dissipation:** Increase the convective cooling coefficient $h$ to maximum. Observe how the temperature profile drops exponentially along the rod rather than linearly ($T(x) \propto e^{-m x}$).
