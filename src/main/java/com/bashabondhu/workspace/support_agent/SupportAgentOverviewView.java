package com.bashabondhu.workspace.support_agent;

public record SupportAgentOverviewView(
        long openTickets,
        long assignedTickets,
        long inProgressTickets,
        long resolvedTickets,
        long highPriorityTickets,
        Long averageResponseMinutes,
        Long averageResolutionMinutes) {}
