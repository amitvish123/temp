import React from 'react';
import './EmptyState.scss'; // Make sure to move the empty state CSS classes here!

export const EmptyState = ({ 
    mainIcon, 
    decoIcons = [], 
    title, 
    description, 
    chips = [] 
}) => {
    return (
        <div className="empty-state-container">
            <div className="empty-state-graphic">
                <div className="empty-ring empty-ring--outer" />
                <div className="empty-ring empty-ring--middle" />
                <div className="empty-icon-wrapper">
                    <i className={`pi ${mainIcon}`} />
                </div>
                
                {decoIcons[0] && (
                    <div className="empty-deco empty-deco--1">
                        <i className={`pi ${decoIcons[0]}`} />
                    </div>
                )}
                {decoIcons[1] && (
                    <div className="empty-deco empty-deco--2">
                        <i className={`pi ${decoIcons[1]}`} />
                    </div>
                )}
                {decoIcons[2] && (
                    <div className="empty-deco empty-deco--3">
                        <i className={`pi ${decoIcons[2]}`} />
                    </div>
                )}
            </div>
            
            <div className="empty-state-body">
                <h3>{title}</h3>
                <p>{description}</p>
            </div>
            
            {chips.length > 0 && (
                <div className="empty-state-chips">
                    {chips.map((chip, index) => (
                        <span key={index} className={`chip chip--${chip.type}`}>
                            <i className={`pi ${chip.icon}`} /> {chip.label}
                        </span>
                    ))}
                </div>
            )}
        </div>
    );
};