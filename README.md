# My Customer Khata - Android APK build project

## Implemented in this starter build
- Customer list, add/edit/delete customer, name + phone
- Add/select a customer photo from the phone gallery
- Debit and credit entries with amount, description and date
- Outstanding balance calculation (Debit adds; Credit subtracts)
- Transaction history
- SMS notification after ledger entry using phone's SIM SMS service (carrier SMS charges may apply)
- UPI collect intent: stores your UPI ID and payee name and opens a compatible UPI app with amount prefilled. Payment must be checked manually before recording credit.
- Local data saved on the phone


## Important limitations (not implemented yet)
- Account creation by phone OTP, cloud backup/sync, cloud-hosted photos, and cross-device restore are not included in this APK build. Those require configuring a Firebase project or another backend; OTP SMS and cloud storage may have provider charges depending on the chosen service.
- No payment gateway is integrated. UPI intent is direct-to-UPI-app and has no app-side gateway fee, but UPI provider/bank terms apply.
- Customer photo selection uses gallery URI; some Android gallery providers may not retain access after app reinstall.

## Build APK for free using GitHub Actions
1. Create a GitHub repository (e.g. MyCustomerKhata).
2. Upload the contents of this project folder into the repository root, including `.github/workflows/build-apk.yml`.
3. Push/commit to branch `main`, or open Actions and run the `Build My Customer Khata APK` workflow manually.
4. When the workflow completes successfully, open its run page and download `MyCustomerKhata-debug-apk` under Artifacts. Extract it to find `app-debug.apk`.
5. Transfer APK to Android phone, tap it, allow install from that source if prompted, and install.


## Notes
- APK is debug-signed for personal use. A release APK would require signing setup.
- Android SMS permission is requested at runtime. SMS only works on a SIM/device that supports sending SMS and may be charged by carrier.
- GitHub Actions usage is subject to the free-plan quota/terms.
