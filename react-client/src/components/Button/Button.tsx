import type { ButtonHTMLAttributes, ReactNode } from "react"
import "./Button.css"

type Variant = "primary" | "github"

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    variant?: Variant
    fullWidth?: boolean
    icon?: string
    children: ReactNode
}

export function Button({
    variant = "primary",
    fullWidth = false,
    icon,
    children,
    className = "",
    ...rest
}: ButtonProps) {
    const classes = [
        "ams-btn",
        `ams-btn--${variant}`,
        fullWidth ? "ams-btn--full" : "",
        className,
    ].filter(Boolean).join(" ")

    return (
        <button className={classes} {...rest}>
            {icon && <i className={`bi ${icon} me-1`}></i>}
            {children}
        </button>
    )
}
