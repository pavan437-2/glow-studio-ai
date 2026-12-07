Requirement DOC
Task / problem statement:
Glow Studio is a salon with four stylists. Bookings come in by phone and WhatsApp and are written in a register. Twice last month two customers were booked with the same stylist at the same time. The owner, Anjali, wants customers to book online by form or by chat, and one screen to run the day.

Goals (what the system must do):
1.	Setup: services with duration and price, stylists, which services each stylist does, working hours, weekly offs, breaks and holidays.
2.	No double bookings: only free slots are offered. If two customers take the same slot at once, only one succeeds and the other sees fresh slots straight away.
3.	Chat booking: the assistant understands requests like "hair colour with Priya on Saturday after 5", including mixed Hindi and English. It books, reschedules and cancels through the same server checks as the form, and confirms the details before saving.
4.	FAQ answers: it answers only from the uploaded price list, policies and FAQs, and shows the source. Allergy or skin questions, and anything it can't answer, go to a handover queue.
5.	Running the day: day and week calendars, walk-ins, and completed or no-show marks. Each morning there is a short AI briefing with draft reminder messages (logged, not sent).
Tech stack:
1.	Front End : React 
2.	Back End : Java
3.	Data  Base :  Mongo DB Atlas
4.	Vector Search : MongoDB Atlas Vector Search
5.	LLM : Gemini Flash
6.	AI integration : Gemini API with function calling
7.	Authentication : Spring Security + JWT
8.	Hosting : Vercel (Front End), Railway (Back End), MongoDB Atlas free tier (database)

Scope and assumptions:
1.	In Scope :

Salon configuration and management.
Manual and AI-based appointment booking.
Appointment cancellation and rescheduling.
Concurrent booking conflict prevention.
Admin dashboard and calendar management.
AI daily briefing and reminder drafts.

2.	Out Scope:

Real WhatsApp, SMS or email delivery.
Instagram and other social media integrations.
Online payments and refunds.
Multiple salon branches.

3.	Assumptions:

Single salon with four initial stylists.
Time zone: Asia/Kolkata.
Appointments follow a 15-minute slot grid.
One service and one stylist per appointment.
Customers provide their name and contact number.
Admin authentication is required.
AI cannot create, cancel or reschedule bookings without explicit customer confirmation.


What the document must contain:
1.	User Stories
2.	Data model (MongoDB collections)
3.	API list
4.	AI design: where AI is used, the prompts and tools, and what happens when the model is wrong or unavailable
Deliverables to list at the end:
1.	Requirements doc in /docs
2.	Public GitHub repo with regular commits
3.	README (setup and environment variables)
4.	Live links
