import { forwardRef, type InputHTMLAttributes } from "react"
import "./Input.css"

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
    label?: string
    icon?: string
}

export const Input = forwardRef<HTMLInputElement, InputProps>(
    ({ label, icon, id, className = "", ...rest }, ref) => {
        const inputId = id ?? rest.name

        return (
            <div className="ams-input">
                {label && (
                    <label htmlFor={inputId} className="ams-input__label">
                        {label}
                    </label>
                )}
                <div className="ams-input__group">
                    {icon && (
                        <span className="ams-input__icon">
                            <i className={`bi ${icon}`}></i>
                        </span>
                    )}
                    <input
                        ref={ref}
                        id={inputId}
                        className={`ams-input__field ${icon ? "ams-input__field--with-icon" : ""} ${className}`}
                        {...rest}
                    />
                </div>
            </div>
        )
    }
)
