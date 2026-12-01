package org.firstinspires.ftc.teamcode.EK10582.subsystem;

import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.GOPOSITION;
import static org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.PUSHPOSITION;
import org.firstinspires.ftc.robotcore.external.Telemetry;

public class Transfer extends Subsystem{
    public enum State {
        GO,
        PUSH
    }

    public State state = State.GO;
    private double targetPosition = Double.NaN;

    public void cycleState() {
        switch (state) {
            case GO:
                state = State.PUSH;
                break;
            case PUSH:
                state = State.GO;
                break;
        }
    }
    public void init(boolean isAuton) {
        state = state.GO;
        targetPosition = Double.NaN;
    }

    public void update(boolean isAuton) {

        double position = GOPOSITION;
        switch (state) {
            case GO:
                position = GOPOSITION;
                break;
            case PUSH:
                position = PUSHPOSITION;
                break;
        }

        if (position != targetPosition) {
            targetPosition = position;
            Robot.getInstance().transferServo.setPosition(position);
        }
    }

    public void stop() {
        Robot.getInstance().transferServo.setPosition(GOPOSITION);
    }

    public void printToTelemetry(Telemetry telemetry) {
        telemetry.addData("Transfer State: ", Robot.getInstance().transferServo.getPosition());
    }

}






