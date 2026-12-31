# Local Setup Guide

## Setting Up AWS Access

This codebase uses AWS resources and contributors need membership in the IAM user group to run locally.

1. **Request AWS access** — Submit a ticket to create an IAM user (recommended username format: `first.last`).
2. **Configure the AWS CLI** — Once your access key is issued (and console sign-in is enabled if you need browser
   access), configure your local profile in `us-east-2`:
   ```bash
   aws configure
   ```
3. **Verify AWS access** — Verify access with:
   ```bash
   aws ssm get-parameter \
     --region us-east-2 \
     --name "/galaxydivided/dev/assets/s3-bucket" \
     --with-decryption
   ```

## Full Setup Instructions

1. Request Access to AWS with [these instructions](#setting-up-aws-access).
2. Create an `.env` file at the root dir and add your desired local PSQL username and password (already covered in
   `.gitignore`; keep those ignore rules intact):
   ```env
   POSTGRES_USER=your_username
   POSTGRES_PASSWORD=your_password
   POSTGRES_DB=galaxydivided
   ```
3. Create `src/main/resources/application-dev.yaml` (already covered in `.gitignore`; keep those ignore rules intact):
   ```yaml
   spring:
     datasource:
       url: jdbc:postgresql://localhost:5432/galaxydivided
       username: your_username
       password: your_password
       driver-class-name: org.postgresql.Driver

   galaxydivided:
     assets:
       sync-enabled: true
   ```