package org.firstinspires.ftc.teamcode.EK10582.subsystem;

import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.GOPOSITION;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.STOPPOSITION;
import org.firstinspires.ftc.robotcore.external.Telemetry;

public class Transfer extends Subsystem{

    public boolean activeTransfer;
    public boolean reverseTransfer;
    public boolean transfer;
    public double power = 0;


    public void init(boolean isAuton) {
        activeTransfer = true;
        reverseTransfer = false;
    }

    public void update(boolean isAuton) {
        if (activeTransfer) {
            power = 0.25;
        } else if (reverseTransfer) {
            power = -0.25;
        } else {
            power = 0.0;
        }

        if (transfer) {
            Robot.getInstance().transferServo.setPower(power);
        } else {
            Robot.getInstance().transferServo.setPower(0.0);
        }
    }

    public void stop() {
    }

    public void printToTelemetry(Telemetry telemetry) {
        telemetry.addData("Transfer State: ", Robot.getInstance().transferServo.getPower());
    }

}






