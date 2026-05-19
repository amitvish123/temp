import { useEffect } from "react";
import { useTooltip } from "./TooltipProvider";

const getPriorityOrder = (preferred) => {
  switch (preferred) {
    case "left":
      return ["left", "right", "bottom", "top"];
    case "right":
      return ["right", "left", "bottom", "top"];
    case "bottom":
      return ["bottom", "top", "left", "right"];
    default:
      return ["top", "bottom", "left", "right"];
  }
};

const hasEnoughSpace = (placement, space) => {
  switch (placement) {
    case "left":
      return space.left > 80;
    case "right":
      return space.right > 80;
    case "top":
      return space.top > 40;
    case "bottom":
      return space.bottom > 40;
    default:
      return false;
  }
};

export const useTooltipTrigger = (text, options = {}) => {
  const { tooltip, setTooltip } = useTooltip();
  const preferred = options.position || "top";
  const offset = options.offset ?? 16; // default = 16px

  const show = (e) => {
    const el = e.currentTarget;
    const rect = el.getBoundingClientRect();

    const space = {
      top: rect.top,
      bottom: window.innerHeight - rect.bottom,
      left: rect.left,
      right: window.innerWidth - rect.right,
    };

    const priority = getPriorityOrder(preferred);
    const placement = priority.find((p) => hasEnoughSpace(p, space)) || "top";

    setTooltip({
      text,
      x: rect.left + rect.width / 2,
      y: rect.top + rect.height / 2,
      placement,
      visible: true,
      offset,
    });
  };

  const hide = () => setTooltip((prev) => ({ ...prev, visible: false }));

  // Update tooltip text dynamically
  useEffect(() => {
    if (tooltip.visible) {
      setTooltip((prev) => ({ ...prev, text }));
    }
  }, [text]);

  return { show, hide };
};

