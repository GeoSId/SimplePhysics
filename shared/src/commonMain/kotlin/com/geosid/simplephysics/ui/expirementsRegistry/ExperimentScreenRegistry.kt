package com.geosid.simplephysics.ui.expirementsRegistry

import androidx.compose.runtime.Composable
import com.geosid.simplephysics.ui.experiments.week1.Day1.StaticStrawExperiment
import com.geosid.simplephysics.ui.experiments.week1.Day2.CitrusBalloonExperiment
import com.geosid.simplephysics.ui.experiments.week1.Day3.PencilWaterBagExperiment
import com.geosid.simplephysics.ui.experiments.week1.Day4.RefractionGlassExperiment
import com.geosid.simplephysics.ui.experiments.week1.Day5.CartesianDiverExperiment
import com.geosid.simplephysics.ui.experiments.week1.Day6.OobleckExperiment
import com.geosid.simplephysics.ui.experiments.week1.Day7.BernoulliBallExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day10.NewtonsCradleExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day11.BrachistochroneExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day12.TerminalVelocityExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day13.StickSlipFrictionExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day14.CompoundPulleyExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day8.ProjectileMotionExperiment
import com.geosid.simplephysics.ui.experiments.week2.Day9.BouncingBallExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day15.KeplerOrbitsExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day16.GyroscopicPrecessionExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day17.CoriolisEffectExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day18.GravitationalSlingshotExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day19.RocheLimitExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day20.LagrangePointsExperiment
import com.geosid.simplephysics.ui.experiments.week3.Day21.ThreeBodyProblemExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day22.PluckedStringExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day23.FourierSeriesExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day24.ChladniPlatesExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day25.AcousticResonanceExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day26.DopplerMachConesExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day27.AcousticBeatsExperiment
import com.geosid.simplephysics.ui.experiments.week4.Day28.TacomaFlutterExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day29.LaserFountainExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day30.ThinFilmInterferenceExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day31.YoungsDoubleSlitExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day32.PrismDispersionExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day33.Polarization3FilterExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day34.DiffractionGratingExperiment
import com.geosid.simplephysics.ui.experiments.week5.Day35.AtmosphericMirageExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day36.MagnusEffectExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day37.VortexRingsExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day38.MarangoniPropulsionExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day39.VenturiTubeExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day40.HydraulicPressExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day41.CapillaryActionExperiment
import com.geosid.simplephysics.ui.experiments.week6.Day42.KarmanVortexExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day43.IdealGasPistonExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day44.BrownianMotionExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day45.LeidenfrostEffectExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day46.StirlingEngineExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day47.MaxwellsDemonExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day48.FourierHeatExperiment
import com.geosid.simplephysics.ui.experiments.week7.Day49.BlackbodyRadiationExperiment
import com.geosid.simplephysics.ui.experiments.week8.Day50.EddyCurrentBrakingExperiment

object ExperimentScreenRegistry {
    val screens: Map<String, @Composable () -> Unit> = mapOf(
        //week 1
        "static_straw" to { StaticStrawExperiment() },
        "citrus_balloon" to { CitrusBalloonExperiment() },
        "pencil_water_bag" to { PencilWaterBagExperiment() },
        "disappearing_glass" to { RefractionGlassExperiment() },
        "cartesian_diver" to { CartesianDiverExperiment() },
        "oobleck" to { OobleckExperiment() },
        "bernoulli_ball" to { BernoulliBallExperiment() },
        //week 2
        "projectile_drag" to { ProjectileMotionExperiment() },
        "bouncing_ball" to { BouncingBallExperiment() },
        "newtons_cradle" to { NewtonsCradleExperiment() },
        "brachistochrone" to { BrachistochroneExperiment() },
        "terminal_velocity" to { TerminalVelocityExperiment() }, //DAY 12
        "stick_slip_friction" to { StickSlipFrictionExperiment() }, //DAY 13
        "compound_pulley" to { CompoundPulleyExperiment() },
        "kepler_orbits" to { KeplerOrbitsExperiment() },
        "gyroscopic_precession" to { GyroscopicPrecessionExperiment() },//DAY 16
        "coriolis_effect" to { CoriolisEffectExperiment() },//DAY 17
        "gravitational_slingshot" to { GravitationalSlingshotExperiment() },//DAY 18
        "roche_limit" to { RocheLimitExperiment() },//DAY 19
        "lagrange_points" to { LagrangePointsExperiment() }, //DAY 20
        "three_body_problem" to { ThreeBodyProblemExperiment() }, //DAY 21
        //week 4
        "plucked_string" to { PluckedStringExperiment() }, //DAY 22
        "fourier_series" to { FourierSeriesExperiment() }, //DAY 23
        "chladni_plates" to { ChladniPlatesExperiment() }, //DAY 24
        "acoustic_resonance_shatter" to { AcousticResonanceExperiment() }, //DAY 25
        "doppler_mach_cones" to { DopplerMachConesExperiment() }, //DAY 26
        "acoustic_beats" to { AcousticBeatsExperiment() }, //DAY 27
        "tacoma_flutter" to { TacomaFlutterExperiment() }, //DAY 28
        //week 5
        "laser_light_fountain" to { LaserFountainExperiment() }, //DAY 29
        "thin_film_interference" to { ThinFilmInterferenceExperiment() }, //DAY 30
        "youngs_double_slit" to { YoungsDoubleSlitExperiment() }, //DAY 31
        "prism_dispersion" to { PrismDispersionExperiment() }, //DAY 32
        "polarization_3_filter" to { Polarization3FilterExperiment() }, //DAY 33
        "diffraction_grating" to { DiffractionGratingExperiment() }, //DAY 34
        "atmospheric_mirage" to { AtmosphericMirageExperiment() }, //DAY 35
        //week 6
        "magnus_effect" to { MagnusEffectExperiment() }, //DAY 36
        "vortex_rings" to { VortexRingsExperiment() }, //DAY 37
        "marangoni_propulsion" to { MarangoniPropulsionExperiment() }, //DAY 38
        "venturi_tube" to { VenturiTubeExperiment() }, //DAY 39
        "hydraulic_press" to { HydraulicPressExperiment() }, //DAY 40
        "capillary_action" to { CapillaryActionExperiment() }, //DAY 41
        "karman_vortex_street" to { KarmanVortexExperiment() }, //DAY 42
        //week 7
        "ideal_gas_piston" to { IdealGasPistonExperiment() }, //DAY 43
        "brownian_motion" to { BrownianMotionExperiment() }, //DAY 44
        "leidenfrost_effect" to { LeidenfrostEffectExperiment() }, //DAY 45
        "stirling_engine" to { StirlingEngineExperiment() }, //DAY 46
        "maxwells_demon" to { MaxwellsDemonExperiment() }, //DAY 47
        "fourier_heat_conduction" to { FourierHeatExperiment() }, //DAY 48
        "blackbody_radiation" to { BlackbodyRadiationExperiment() }, //DAY 49
        //week 8
        "eddy_current_braking" to { EddyCurrentBrakingExperiment() }, //DAY 50
    )

    fun isReleased(id: String): Boolean = screens.containsKey(id)

    fun getScreen(id: String): (@Composable () -> Unit)? = screens[id]
}
