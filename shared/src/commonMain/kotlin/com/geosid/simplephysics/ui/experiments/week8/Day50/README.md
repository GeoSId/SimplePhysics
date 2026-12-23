# Day 50: Eddy Current Magnetic Braking

> **Week 8: Electromagnetism • Magnetic Induction, Lenz's Law & Ohmic Damping**  
> *Topic Subtitle: Lenz's Law & Induced Counter-EMF*

---

## 1. Physical Phenomenon & Intuitive Background

**Visual Hook:** Drop a strong neodymium magnet down a thick non-magnetic copper pipe and watch it glide in eerie slow motion like anti-gravity, while an identical magnet in an acrylic tube plummets in under half a second.

### Scientific Principles & Mechanism
Copper is **non-ferromagnetic** (a stationary magnet does not stick to it). However, copper is an extraordinary electrical conductor ($\sigma = 5.96 \times 10^7\text{ S/m}$). As the magnet falls, its changing magnetic flux sweeps through the pipe walls, inducing circular **eddy currents** via Faraday's Law. By **Lenz's Law**, these induced currents flow in opposite directions below and above the falling dipole:
- **Below the magnet:** The eddy ring creates an opposing magnetic pole that **repels** the approaching magnet upward.
- **Above the magnet:** The eddy ring creates an attracting magnetic pole that **pulls** the receding magnet upward.

Both loops combine to produce a velocity-proportional magnetic braking force that rapidly stabilizes the magnet at a slow terminal velocity, converting gravitational potential energy directly into **Joule heat** inside the copper wall.

### Laboratory / Kitchen Protocol (Try It At Home)
> Slide a strong neodymium magnet down a slanted aluminum baking sheet or thick copper pipe and compare its slow glide to a plastic block or a drop through a cardboard tube.

---

## 2. Mathematical Foundation: The 3 Pillars

### Pillar 1: Governing Law & Magnetic Braking Force (Faraday + Lenz + Lorentz)
For a cylindrical dipole magnet of magnetic moment $m_d$ falling along the axis of a conducting pipe of inner radius $R$, wall thickness $d \ll R$, and electrical conductivity $\sigma$, the radial magnetic field on the pipe wall at axial offset $z$ is:

$$
B_r(z) = \frac{3\mu_0 m_d}{4\pi} \frac{R\,z}{(R^2 + z^2)^{5/2}}
$$

By Faraday's Law, the induced azimuthal electric field $E_\phi = v B_r(z)$ drives a circular eddy current density $J_\phi(z) = \sigma v B_r(z)$. Integrating the vertical Lorentz force $dF_z = (J_\phi B_r)\, 2\pi R d\, dz$ over the tube yields the exact analytical magnetic damping coefficient $b$:

$$
\mathcal{E} = -\frac{d\Phi_B}{dt}, \qquad F_{\text{eddy}} = b\,v, \qquad b = \frac{45}{1024}\frac{\mu_0^2 m_d^2 \sigma d}{R^4}
$$

### Pillar 2: Kinematics & Terminal Velocity Constraint
Inside the conductive pipe, Newton's Second Law gives a linear first-order differential equation:

$$
m\frac{dv}{dt} = mg - b\,v
$$

Solving for velocity from rest yields exponential relaxation toward an exact terminal velocity $v_t$:

$$
v(t) = v_t\left(1 - e^{-(b/m)t}\right), \qquad v_t = \frac{mg}{b}
$$

For a $35\text{ g}$ N52 magnet ($m_d = 2.0\text{ A}\cdot\text{m}^2$) inside a $2.5\text{ mm}$ thick copper pipe ($R = 11\text{ mm}$), $b \approx 2.83\text{ N}\cdot\text{s/m}$ and $v_t \approx 0.12\text{ m/s}$ — taking over 8 seconds to drop 1 meter instead of $0.45\text{ s}$ in free fall.

### Pillar 3: Energy Conservation & Ohmic Joule Heating
The missing kinetic energy does not vanish: eddy currents encountering finite resistivity $\rho = 1/\sigma$ dissipate mechanical work into thermal energy inside the pipe walls at rate:

$$
P_{\text{Joule}} = F_{\text{eddy}}\cdot v = b\,v^2 = \int \frac{J_\phi^2}{\sigma}\,dV
$$

Across the fall, gravitational potential energy is strictly conserved as:

$$
mg\Delta y = \Delta K + \int P_{\text{Joule}}\,dt = \Delta K + Q_{\text{Joule}}
$$

---

## 3. Physical Parameter Table

| Symbol | Quantity | Default / Range | SI Unit |
| :--- | :--- | :--- | :--- |
| $\mu_0$ | Vacuum magnetic permeability | $4\pi \times 10^{-7}$ | $\text{T}\cdot\text{m/A}$ |
| $\sigma$ | Pipe electrical conductivity | $0$ (Acrylic) to $6.30 \times 10^7$ (Silver) | $\text{S/m}$ |
| $m_d$ | Magnet dipole moment | $2.0$ ($0.5\text{–}4.0$) | $\text{A}\cdot\text{m}^2$ |
| $d$ | Pipe wall thickness | $2.5$ ($0.5\text{–}5.0$) | $\text{mm}$ |
| $R$ | Inner pipe radius | $11.0$ | $\text{mm}$ |
| $m$ | Magnet mass | $0.035$ | $\text{kg}$ |
| $L$ | Conductive tube length | $1.00$ | $\text{m}$ |
| $g$ | Gravitational acceleration | $9.81$ | $\text{m/s}^2$ |

---

## 4. Kotlin Compose Numerical Stepping & Architecture

- **Primary Composable:** [`EddyCurrentBrakingExperiment`](./EddyCurrentBrakingExperiment.kt)
- **Package:** `com.geosid.simplephysics.ui.experiments.week8.Day50`
- **Stiff-Damping Substepping:** Inside `LaunchedEffect` using `withFrameNanos`, each frame is subdivided into 12 substeps ($\Delta t_{\text{sub}} = \Delta t / 12$) so strong silver/copper damping ($b/m > 80\text{ s}^{-1}$) remains unconditionally stable without overshoot.
- **Smooth Pipe Boundary Immersion:** `pipeImmersionFactor(yM)` smoothly ramps $b_{\text{eff}}$ as the magnet enters the top rim ($y = 0$) and exits the bottom ($y = 1.0\text{ m}$), realistically capturing the sudden acceleration out of the bottom of the tube.
- **Dual-Tube Visual Comparison:** Renders the conductive cutaway pipe alongside a dashed free-fall acrylic reference tube, counter-rotating 3D-perspective eddy current rings (Emerald below, Amber above), live force vectors ($m\vec{g}$ vs $\vec{F}_{\text{eddy}}$), a 24-bin thermal Joule wall glow, and a live $v(t)$ mini-oscilloscope.
- **Direct Touch Manipulation:** Dragging the magnet vertically inside the pipe dynamically induces eddy current glow and wall heating proportional to drag speed; tapping drops both magnets simultaneously for a fresh race.
