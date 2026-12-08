# Day 49: Blackbody Radiation & Planck Curves

> **Week 7: Thermodynamics • Quantum Thermal Emission & Spectral Curves**  
> *Topic Subtitle: Thermal Emission Spectra, Planck's Law & Wien's Displacement Law*

---

## 1. Physical Phenomenon & Intuitive Background

**Visual Hook:** Heat an ideal blackbody cavity from $1{,}000\text{ K}$ to $15{,}000\text{ K}$ and watch its color shift from deep glowing red to pure solar white to electric blue—while its spectral peak marches from the infrared straight across the visible rainbow into the ultraviolet.

### Scientific Principles & Mechanism
At the end of the 19th century, classical electromagnetism and the equipartition theorem predicted the **Rayleigh-Jeans Law**, which stated that spectral radiance grows inversely with the fourth power of wavelength ($\propto \lambda^{-4}$). This meant any warm object should emit infinite energy at short ultraviolet wavelengths—the famous **Ultraviolet Catastrophe**.

In 1900, Max Planck resolved this crisis by introducing **energy quantization**: electromagnetic oscillators inside a cavity can only exchange energy in discrete packets (quanta) of size $E = n h f = n \frac{h c}{\lambda}$. At short wavelengths where $h c / \lambda \gg k_B T$, high-energy modes are exponentially suppressed, pulling the curve smoothly down to zero and inaugurating quantum mechanics.

### Laboratory / Kitchen Protocol (Try It At Home)
> Dim an incandescent light bulb with a dimmer dial (or watch a stove coil heat up): notice how the filament color shifts from dark infrared-red ($\sim 1{,}200\text{ K}$) to warm orange-yellow ($\sim 2{,}800\text{ K}$) as the Planck peak moves closer to the visible spectrum!

---

## 2. The Three Pillars of Blackbody Radiation

### Pillar 1: Governing Law — Planck's Law of Spectral Radiance
The spectral radiance $B(\lambda, T)$ emitted per unit area, per unit solid angle, per unit wavelength by a body of emissivity $\varepsilon$ at absolute temperature $T$ is:

$$
B(\lambda, T) = \varepsilon \cdot \frac{2 h c^2}{\lambda^5} \cdot \frac{1}{e^{\frac{h c}{\lambda k_B T}} - 1}
$$

Equivalently, the spectral energy density inside an isotropic cavity is:

$$
u(\lambda, T) = \frac{4\pi}{c} B(\lambda, T) = \frac{8\pi h c}{\lambda^5 \left(e^{\frac{h c}{\lambda k_B T}} - 1\right)}
$$

In the classical long-wavelength limit ($h c \ll \lambda k_B T$), $e^{h c / (\lambda k_B T)} - 1 \approx \frac{h c}{\lambda k_B T}$, recovering the diverging **Rayleigh-Jeans Law**:

$$
B_{\text{RJ}}(\lambda, T) = \varepsilon \cdot \frac{2 c k_B T}{\lambda^4}
$$

### Pillar 2: Spectral Peak Constraint — Wien's Displacement Law
Setting $\frac{\partial B(\lambda, T)}{\partial \lambda} = 0$ yields the transcendental equation $x e^x / (e^x - 1) = 5$ ($x \approx 4.965114$), giving the exact peak emission wavelength inversely proportional to temperature:

$$
\lambda_{\max} \cdot T = b = 2.897771955 \times 10^{-3}\text{ m}\cdot\text{K}
$$

As temperature increases, $\lambda_{\max}$ shifts continuously from Infrared (Candle: $1{,}525\text{ nm}$ at $1{,}900\text{ K}$) through Visible Green-Yellow (Sun: $502\text{ nm}$ at $5{,}778\text{ K}$) into Ultraviolet (Rigel: $239\text{ nm}$ at $12{,}100\text{ K}$).

### Pillar 3: Total Energy Conservation — Stefan-Boltzmann Law & Photon Quanta
Integrating Planck's spectral radiance over all wavelengths $\lambda \in (0, \infty)$ and the hemisphere yields the total radiated power per unit surface area (radiant exitance $j^*$):

$$
j^* = \int_0^\infty \pi B(\lambda, T)\, d\lambda = \varepsilon \cdot \sigma \cdot T^4
$$

Each individual emitted photon carries discrete quantum energy:

$$
E_{\text{photon}} = h f = \frac{h c}{\lambda} \approx \frac{1239.84\text{ eV}\cdot\text{nm}}{\lambda\text{ (nm)}}
$$

---

## 3. Physical Parameters & SI Constants

| Symbol | Quantity | Value / Range | SI Units |
| :--- | :--- | :--- | :--- |
| $h$ | Planck Constant | $6.62607015 \times 10^{-34}$ | $\text{J}\cdot\text{s}$ |
| $c$ | Speed of Light in Vacuum | $2.99792458 \times 10^8$ | $\text{m/s}$ |
| $k_B$ | Boltzmann Constant | $1.380649 \times 10^{-23}$ | $\text{J/K}$ |
| $b$ | Wien's Displacement Constant | $2.897771955 \times 10^{-3}$ | $\text{m}\cdot\text{K}$ |
| $\sigma$ | Stefan-Boltzmann Constant | $5.670374419 \times 10^{-8}$ | $\text{W}\cdot\text{m}^{-2}\cdot\text{K}^{-4}$ |
| $T$ | Absolute Temperature | $1{,}000 \text{ to } 15{,}000$ | $\text{K}$ |
| $\varepsilon$ | Surface Emissivity | $0.10 \text{ to } 1.00$ | dimensionless |
| $\lambda$ | Wavelength Domain | $100 \text{ to } 3{,}000$ | $\text{nm}$ |

---

## 4. Simulation Architecture & Code Breakdown

### Source Location
- **Primary Composable:** [`BlackbodyRadiationExperiment`](./BlackbodyRadiationExperiment.kt)
- **Package:** `com.geosid.simplephysics.ui.experiments.week7.Day49`

### Numerical & Visual Pipeline
1. **Exact Double-Precision Planck Evaluator (`planckSpectralRadiance`):** Computes $B(\lambda, T)$ across 140 sample bins from $100\text{ nm}$ to $3{,}000\text{ nm}$ with overflow protection (`exponent > 700.0`).
2. **Ultraviolet Catastrophe Overlay (`drawRayleighJeansCurve`):** Computes $B_{\text{RJ}}(\lambda, T) = 2 c k_B T / \lambda^4$ in real time and plots it as a dashed coral curve diverging vertically in the UV band.
3. **Planckian Chromaticity Engine (`temperatureToColor`):** Maps $T \in [1{,}000, 15{,}000]\text{ K}$ to realistic perceived sRGB blackbody color for the glowing radiator sphere and curve fill.
4. **Interactive Photon & Probe Engine:** `LaunchedEffect` + `withFrameNanos` animates quantized photon wavepackets emitted from the blackbody core, while drag/tap pointer gestures move the spectral probe $\lambda_{\text{probe}}$ to read live photon energy $E = h c / \lambda$ in electron-volts (eV).
