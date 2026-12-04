package model;

// PILLAR: Inheritance (abstract parent of User and Patient) + Encapsulation
/** Abstract base for every human in the system. */
public abstract class Person {

    private String fullName;

    protected Person() {
    }

    protected Person(String fullName) {
        this.setFullName(fullName);
    }

    public String getFullName() {
        return fullName;
    }

    public final void setFullName(String fullName) {
        this.fullName = Validators.required("Full name", fullName, 100);
    }

    /** Polymorphic description of what kind of person this is (role or "Patient"). */
    public abstract String getType();
}
