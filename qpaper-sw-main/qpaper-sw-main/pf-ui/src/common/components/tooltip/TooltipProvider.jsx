import React, { createContext, useContext, useState, useRef, useLayoutEffect } from "react";
import ReactDOM from "react-dom";
import './Tooltip.scss'

const TooltipContext = createContext(null);
export const useTooltip = () => useContext(TooltipContext);

export const TooltipProvider = ({ children }) => {
  const [tooltip, setTooltip] = useState({
    text: "",
    x: 0,
    y: 0,
    placement: "top",
    visible: false,
    offset: 16
  });

  const tooltipRef = useRef(null);

  useLayoutEffect(() => {
    if (!tooltip.visible || !tooltipRef.current) return;

    const el = tooltipRef.current;
    const rect = el.getBoundingClientRect();

    let adjX = tooltip.x;
    let adjY = tooltip.y;
    const currentOffset = tooltip.offset ?? 16;

    // 1. Calculate Base Position
    if (tooltip.placement === "top") {
      adjX -= rect.width / 2;
      adjY -= rect.height + currentOffset;
    } else if (tooltip.placement === "bottom") {
      adjX -= rect.width / 2;
      adjY += currentOffset;
    } else if (tooltip.placement === "left") {
      adjX -= rect.width + currentOffset;
      adjY -= rect.height / 2;
    } else if (tooltip.placement === "right") {
      adjX += currentOffset;
      adjY -= rect.height / 2;
    }

    // 2. Prevent Horizontal Overflow (Screen Edge Collision)
    const viewportWidth = window.innerWidth;
    const padding = 16; // Keep 10px from edge

    if (tooltip.placement === "top" || tooltip.placement === "bottom") {
      // Right Edge Check
      if (adjX + rect.width > viewportWidth - padding) {
        adjX = viewportWidth - rect.width - padding;
      }
      // Left Edge Check
      if (adjX < padding) {
        adjX = padding;
      }
    }

    // 3. Apply Coordinates
    el.style.left = `${adjX}px`;
    el.style.top = `${adjY}px`;

  // Added tooltip.x and tooltip.y to dependencies
  }, [tooltip.text, tooltip.visible, tooltip.placement, tooltip.x, tooltip.y, tooltip.offset]);

  return (
    <TooltipContext.Provider value={{ tooltip, setTooltip }}>
      {children}
      {ReactDOM.createPortal(
        <div
          ref={tooltipRef}
          className={`global-tooltip ${tooltip.visible ? "show" : ""} ${tooltip.placement}`}
        >
          {tooltip.text}
        </div>,
        document.body
      )}
    </TooltipContext.Provider>
  );
};