import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';

import { UserRoutingModule } from './user-routing.module';
import { UserDashboardComponent } from './user-dashboard/user-dashboard.component';
import { ProductListComponent } from './product-list/product-list.component';
import { CartComponent } from './cart/cart.component';
import { CheckoutComponent } from './checkout/checkout.component';
import { UserProfileComponent } from './user-profile/user-profile.component';

@NgModule({
  declarations: [
    UserDashboardComponent,
    ProductListComponent,
    CartComponent,
    CheckoutComponent,
    UserProfileComponent
  ],
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterModule, UserRoutingModule]
})
export class UserModule {}
