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
package com.team2813.lib2813.subsystems;

import com.team2813.lib2813.robot.PeriodicRegistry;
import com.team2813.lib2813.robot.SimplePeriodicRegistry;
import java.util.HashMap;
import java.util.Map;
import org.wpilib.command2.CommandScheduler;
import org.wpilib.command2.SubsystemBase;
import org.wpilib.framework.RobotBase;
import org.wpilib.telemetry.Telemetry;
import org.wpilib.telemetry.TelemetryLoggable;
import org.wpilib.telemetry.TelemetryTable;
import org.wpilib.tunable.ComplexTunable;
import org.wpilib.tunable.TunableRegistry;

/**
 * A base for subsystems that has APIs to support modular code.
 *
 * <p>Provides access to {@link PeriodicRegistry}, which can be passed to reusable components.
 */
public abstract class ModularSubsystem extends SubsystemBase {
  private final Map<String, TelemetryLoggable> children = new HashMap<>();
  private final SimplePeriodicRegistry periodicRegistry = new SimplePeriodicRegistry();

  /** Constructor. Telemetry/log name defaults to the classname. */
  protected ModularSubsystem() {}

  /**
   * Constructor.
   *
   * @param name Name of the subsystem for telemetry and logging.
   */
  protected ModularSubsystem(String name) {
    super(name);
  }

  /**
   * Gets a periodic registry for registering functions to periodically be called by this subsystem.
   */
  protected final PeriodicRegistry getPeriodicRegistry() {
    return periodicRegistry;
  }

  /**
   * Associates a module with this Subsystem.
   *
   * @param name The name to give child
   * @param child The module
   */
  protected final void addChild(String name, Object child) {
    if (child instanceof TelemetryLoggable loggable) {
      children.put(name, loggable);
    }
    if (child instanceof ComplexTunable tunable) {
      TunableRegistry.publish("/" + getName() + "/" + name, tunable);
    }
  }

  @Override
  public void logTo(TelemetryTable table) {
    super.logTo(table);
    for (var entry : children.entrySet()) {
      TelemetryLoggable child = entry.getValue();
      String name = entry.getKey();
      child.logTo(table.getTable(name));
    }
  }

  /**
   * Called periodically by the {@link CommandScheduler}.
   *
   * <p>This is intentionally marked as final; subclasses should use {@link #getPeriodicRegistry()}.
   */
  @Override
  public final void periodic() {
    periodicRegistry.callPeriodicFunctions();
    if (RobotBase.isSimulation()) {
      periodicRegistry.callSimulationPeriodicFunctions();
    }
    Telemetry.log(getName(), this);
  }
}
