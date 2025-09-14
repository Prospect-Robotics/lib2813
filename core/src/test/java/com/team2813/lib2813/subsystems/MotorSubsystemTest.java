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

import static com.google.common.truth.Truth.assertThat;
import static org.wpilib.units.Units.Rotations;

import com.team2813.lib2813.control.ControlMode;
import com.team2813.lib2813.testing.FakeEncoder;
import com.team2813.lib2813.testing.FakeMotor;
import com.team2813.lib2813.testing.junit.jupiter.InitWPILib;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.wpilib.telemetry.TelemetryRegistry;
import org.wpilib.tunable.MockTunableBackend;
import org.wpilib.tunable.TunableRegistry;
import org.wpilib.units.Units;
import org.wpilib.units.measure.Angle;

@InitWPILib
public class MotorSubsystemTest {

  class Elevator extends MotorSubsystem<Elevator.Position> {

    enum Position implements Supplier<Angle> {
      BOTTOM(-0.212500),
      TOP(16.358496);

      private final Angle position;

      Position(double position) {
        this.position = Rotations.of(position);
      }

      @Override
      public Angle get() {
        return position;
      }
    }

    Elevator() {
      super(
          new MotorSubsystemConfiguration(new FakeMotor(), new FakeEncoder())
              .controlMode(ControlMode.VOLTAGE)
              .acceptableError(1.7)
              .PID(0.2, 0.001, 0.001)
              .rotationUnit(Units.Radians)
              .startingPosition(Position.TOP));
    }
  }

  @BeforeEach
  void initializeTelemetry() {
    TelemetryRegistry.reset();
  }

  @AfterEach
  void tearDownTelemetry() {
    TelemetryRegistry.reset();
  }

  @Test
  public void publishesControllerToTunableRegistry() {
    try (MockTunableBackend backend = new MockTunableBackend()) {
      TunableRegistry.registerBackend("", backend);
      Elevator elevator = new Elevator();
      double p = backend.getDouble("/Elevator/controller/p");

      assertThat(p).isWithin(0.01).of(0.2);
    }
  }
}
