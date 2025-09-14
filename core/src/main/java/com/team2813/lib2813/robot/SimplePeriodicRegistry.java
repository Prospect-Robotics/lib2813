/*
Copyright 2026-2027 Prospect Robotics SWENext Club

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
*/
package com.team2813.lib2813.robot;

import java.util.ArrayList;
import java.util.List;

/**
 * {@link PeriodicRegistry} implementation that supports calling registered callbacks.
 *
 * <p>Most code should not directly use this class. Subsystems can extend {@link
 * com.team2813.lib2813.subsystems.ModularSubsystem} to get access to an instance of {@link
 * PeriodicRegistry}.
 *
 * <p>Alternatively, the main robot code can construct this class, as long as it calls {@link
 * #callPeriodicFunctions()} in {@code robotPeriodic()} and {@link
 * #callSimulationPeriodicFunctions()} in {@code simulationPeriodic()}.
 */
public final class SimplePeriodicRegistry implements PeriodicRegistry {
  private final List<Runnable> periodicFunctions = new ArrayList<>();
  private final List<Runnable> simulationPeriodicFunctions = new ArrayList<>();

  @Override
  public void addPeriodic(Runnable callback) {
    periodicFunctions.add(callback);
  }

  @Override
  public void addSimulationPeriodic(Runnable callback) {
    simulationPeriodicFunctions.add(callback);
  }

  /** Calls all the callbacks added via {@link #addPeriodic(Runnable)}. */
  public void callPeriodicFunctions() {
    periodicFunctions.forEach(Runnable::run);
  }

  /** Calls all the callbacks added via {@link #addSimulationPeriodic(Runnable)}. */
  public void callSimulationPeriodicFunctions() {
    simulationPeriodicFunctions.forEach(Runnable::run);
  }
}
