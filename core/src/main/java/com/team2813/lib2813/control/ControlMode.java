/*
Copyright 2023-2026 Prospect Robotics SWENext Club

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
package com.team2813.lib2813.control;

import org.wpilib.hardware.motor.MotorController;

public enum ControlMode {
  VOLTAGE {
    @Override
    public void setOutput(MotorController motor, double output) {
      motor.setVoltage(output);
    }
  },
  THROTTLE {
    @Override
    public void setOutput(MotorController motor, double output) {
      motor.setThrottle(output);
    }
  };

  /**
   * Sets the output on the given motor to the given value
   *
   * @param motor the motor.
   * @param output the output value; interpretation depends on the {@link ControlMode} value.
   */
  public abstract void setOutput(MotorController motor, double output);
}
