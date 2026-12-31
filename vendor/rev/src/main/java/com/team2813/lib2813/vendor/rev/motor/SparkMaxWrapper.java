/*
Copyright 2024-2026 Prospect Robotics SWENext Club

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
package com.team2813.lib2813.vendor.rev.motor;

import static org.wpilib.units.Units.Amps;

import com.revrobotics.PersistMode;
import com.revrobotics.RelativeEncoder;
import com.revrobotics.ResetMode;
import com.revrobotics.spark.ClosedLoopSlot;
import com.revrobotics.spark.SparkLowLevel;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.AlternateEncoderConfig;
import com.revrobotics.spark.config.ClosedLoopConfig;
import com.revrobotics.spark.config.SparkBaseConfig;
import com.revrobotics.spark.config.SparkMaxConfig;
import com.team2813.lib2813.control.ControlMode;
import com.team2813.lib2813.control.InvertType;
import com.team2813.lib2813.control.PIDMotor;
import com.team2813.lib2813.vendor.rev.InvertTypes;
import com.team2813.lib2813.vendor.rev.RevUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.wpilib.hardware.bus.CANPort;
import org.wpilib.internal.UnitTelemetry;
import org.wpilib.telemetry.TelemetryLoggable;
import org.wpilib.telemetry.TelemetryTable;
import org.wpilib.units.Units;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.AngularVelocity;
import org.wpilib.units.measure.Current;

public class SparkMaxWrapper implements PIDMotor, TelemetryLoggable {
  private final List<SparkMax> followers = new ArrayList<>();
  private final SparkMax motor;
  private final RelativeEncoder encoder;
  private final boolean inverted;
  private final SparkBaseConfig config;
  private final ResetMode resetMode;
  private final PersistMode persistMode;

  /**
   * Create a new object to control a SPARK MAX motor Controller
   *
   * @param canPort The CAN port this device is connected to.
   * @param deviceId The device ID.
   * @param type The motor type connected to the controller. Brushless motor wires must be connected
   *     to their matching colors and the hall sensor must be plugged in. Brushed motors must be
   *     connected to the Red and Black terminals only.
   * @param invertType Whether the motor is inverted
   */
  public SparkMaxWrapper(
      CANPort canPort, int deviceId, SparkLowLevel.MotorType type, InvertType invertType) {
    motor = new SparkMax(canPort, deviceId, type);
    this.inverted = toSparkMaxInvert(invertType);
    config = new SparkMaxConfig().apply(new AlternateEncoderConfig().inverted(this.inverted));
    persistMode = PersistMode.kNoPersistParameters;
    resetMode = ResetMode.kResetSafeParameters;
    RevUtils.revConfig(() -> motor.configure(config, resetMode, persistMode));
    encoder = motor.getEncoder();
  }

  @Override
  public void logTo(TelemetryTable table) {
    Angle position = getPositionMeasure();
    UnitTelemetry.log(table, "Position", position.magnitude(), position.unit());
    AngularVelocity velocity = getVelocityMeasure();
    UnitTelemetry.log(table, "Velocity", velocity.magnitude(), velocity.unit());
    table.log("AppliedCurrent", getAppliedCurrent().in(Amps));
    table.log("Throttle", getThrottle());
  }

  @Override
  public void set(ControlMode controlMode, double demand) {
    set(controlMode, demand, 0);
  }

  @Override
  public void set(ControlMode controlMode, double demand, double feedForward) {
    switch (controlMode) {
      case VOLTAGE:
        motor.setVoltage(demand);
        break;
      case DUTY_CYCLE:
      default:
        motor.setThrottle(demand);
        break;
    }
  }

  @Override
  public void setVoltage(double voltage) {
    motor.setVoltage(voltage);
  }

  @Override
  public void setThrottle(double throttle) {
    motor.setThrottle(throttle);
  }

  @Override
  public Angle getPositionMeasure() {
    return Units.Rotations.of(encoder.getPosition().get());
  }

  @Override
  public Current getAppliedCurrent() {
    return Units.Amps.of(motor.getOutputCurrent().get());
  }

  @Override
  public void stopMotor() {
    motor.stopMotor();
  }

  @Override
  public void setPosition(Angle position) {
    encoder.setPosition(position.in(Units.Rotations));
  }

  @Override
  public AngularVelocity getVelocityMeasure() {
    return Units.Rotations.per(Units.Minute).of(encoder.getVelocity().get());
  }

  @Override
  public void configPIDF(int slot, double p, double i, double d, double f) {
    ClosedLoopSlot[] slots = ClosedLoopSlot.values();
    if (slot < 0 || slot > slots.length) {
      throw new RuntimeException("Invalid slot!");
    }
    ClosedLoopSlot cSlot = slots[slot];
    ClosedLoopConfig closedLoopConfig = new ClosedLoopConfig().pid(p, i, d, cSlot);
    closedLoopConfig.feedForward.kV(f, cSlot);
    config.apply(closedLoopConfig);
    RevUtils.revConfig(() -> motor.configure(config, resetMode, persistMode));
  }

  @Override
  public void configPIDF(double p, double i, double d, double f) {
    configPIDF(0, p, i, d, f);
  }

  @Override
  public void configPID(int slot, double p, double i, double d) {
    configPIDF(slot, p, i, d, 0);
  }

  @Override
  public void configPID(double p, double i, double d) {
    configPIDF(0, p, i, d, 0);
  }

  public void addFollower(
      CANPort canPort, int deviceId, SparkLowLevel.MotorType type, InvertType invertType) {
    SparkMax follower = new SparkMax(canPort, deviceId, type);
    boolean isInverted =
        switch (invertType) {
          case CLOCKWISE, COUNTER_CLOCKWISE -> toSparkMaxInvert(invertType);
          case FOLLOW_MASTER -> this.inverted;
          case OPPOSE_MASTER -> !this.inverted;
        };
    RevUtils.revConfig(
        () ->
            follower.configure(
                new SparkMaxConfig().follow(motor).inverted(isInverted), resetMode, persistMode));
    followers.add(follower); // add to follower list so CANSparkMax follower object is preserved
  }

  private static boolean toSparkMaxInvert(InvertType invertType) {
    Objects.requireNonNull(invertType, "invertType should not be null");
    return InvertTypes.toSparkMaxInvert(invertType)
        .orElseThrow(
            () ->
                new IllegalArgumentException("invertType must be CLOCKWISE or COUNTER_CLOCKWISE"));
  }

  @Override
  public double getThrottle() {
    return motor.getThrottle();
  }

  @Override
  public void setInverted(boolean isInverted) {
    config.inverted(isInverted);
    RevUtils.revConfig(() -> motor.configure(config, resetMode, persistMode));
  }

  @Override
  public boolean getInverted() {
    return motor.configAccessor.getInverted();
  }
}
