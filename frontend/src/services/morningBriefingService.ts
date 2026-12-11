import api from "./api";

import type {

    MorningBriefingStats,

    MorningBriefingResponse

} from "../types/morningBriefing";


// Retrieve today's actual statistics.

export async function getMorningBriefingStats(

    signal?: AbortSignal

): Promise<MorningBriefingStats> {

    const response =
        await api.get<MorningBriefingStats>(

            "/admin/briefing/stats",

            {
                signal
            }
        );

    return response.data;
}


// Generate AI morning briefing.

export async function generateMorningBriefing(

    signal?: AbortSignal

): Promise<MorningBriefingResponse> {

    const response =
        await api.post<MorningBriefingResponse>(

            "/admin/briefing/generate",

            undefined,

            {
                signal,

                timeout: 90000
            }
        );

    return response.data;
}